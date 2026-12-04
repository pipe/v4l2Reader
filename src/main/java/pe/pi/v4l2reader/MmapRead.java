package pe.pi.v4l2reader;

import java.nio.file.Files;
import com.phono.srtplight.Log;
import java.io.IOException;
import java.lang.foreign.*;
import static java.lang.foreign.ValueLayout.*;
import static java.lang.foreign.MemoryLayout.PathElement.*;
import java.util.function.Consumer;
import java.nio.ByteBuffer;
import java.util.HashMap;
import static pe.pi.v4l2reader.V4l2Ioctls.MAP_SHARED;
import static pe.pi.v4l2reader.V4l2Ioctls.PROT_READ;
import static pe.pi.v4l2reader.V4l2Ioctls.PROT_WRITE;
import static pe.pi.v4l2reader.V4l2Ioctls.VIDIOC_DQBUF;
import static pe.pi.v4l2reader.V4l2Ioctls.VIDIOC_G_CTRL;
import static pe.pi.v4l2reader.V4l2Ioctls.VIDIOC_QBUF;
import static pe.pi.v4l2reader.V4l2Ioctls.VIDIOC_QUERYBUF;
import static pe.pi.v4l2reader.V4l2Ioctls.VIDIOC_S_CTRL;
import static pe.pi.v4l2reader.V4l2Structs.V4L2_CID_BASE;
import static pe.pi.v4l2reader.V4l2Structs.v4l2_control;

/**
 *
 * @author thp
 */
public class MmapRead extends V4l2Ioctls implements MmapReader, ControlMapper {

    java.nio.file.Path path;

    V4l2Buffer buffers[];
    int videoDev = 0;
    int width;
    int height;
    private HashMap<String, V4l2ExtControl> controlMap;

    public MmapRead(String dev) throws Throwable {
        this(dev, 1920, 1080, 30);
    }

    public MmapRead(String dev, int w, int h, int rate) throws Throwable {
        this(dev, w, h, rate, V4L2_PIX_FMT_NV12);
    }

    protected MmapRead(String dev, int w, int h, int rate, int fmt) throws Throwable {
        super();
        width = w;
        height = h;
        path = java.nio.file.Paths.get(dev);
        if (Files.isReadable(path)) {
            setup(rate, fmt);
        } else {
            Log.error("cant read " + path);
        }
    }

    public ByteBuffer process(ByteBuffer frame) {
        return frame;
    }

    @Override
    public ByteBuffer read() throws Throwable {
        ByteBuffer ret = null;
        var buf = dqBuffer();
        int index = buf.getInt("index");
        Log.verb("bb index is " + index);

        ByteBuffer fb = buf.asByteBuffer();
        var sb = fb.slice(0, buf.bytesUsed);
        ret = process(sb);

        enqueueBuffer(buf);
        return ret;
    }

    public void videoEnable(boolean enable) throws Throwable {

        long act = enable ? VIDIOC_STREAMON : VIDIOC_STREAMOFF;
        int ret = (int) ioctl.invoke(capturedErrno, videoDev, act, videoCapture);
        if (ret < 0) {
            Log.error("Unable to " + (enable ? "start" : "stop") + " streaming ");
        } else {
            Log.info("Streaming enabled " + enable);
        }
    }

    @Override
    public void startCap() throws Throwable {
        videoEnable(true);

    }

    void enqueueBuffer(V4l2Buffer buf) throws Throwable {
        int ret = buf.eq();
        if (ret < 0) {
            Log.error("Unable to queue buffer");
        } else {
            Log.verb("buffer enqueued");
        }
    }

    public int setup(int framerate, int format) throws Throwable {
        // Define native methods

        Log.debug("in setup()");

        Log.debug("common functions allocated");

        MemorySegment devName = arena.allocateFrom(path.toString());

        int fd = (int) open.invoke(devName, O_RDWR);
        if (fd < 0) {
            Log.error("Failed to open video device");
            return fd;
        }
        videoDev = fd;
        Log.debug("opened " + path);

        setFormat(libc, arena, fd, format);
        setSpeed(libc, arena, fd, framerate);

        Log.debug("set format for " + path);

        int bcount = requestCaptureBuffers(fd, arena, libc);
        Log.debug("requested capture buffers for " + path + " got " + bcount);
        buffers = new V4l2Buffer[bcount];
        for (int i = 0; i < bcount; i++) {
            buffers[i] = mapBuffer(fd, arena, libc, i);
            Log.verb("buffer[" + i + "] = " + buffers[i]);
        }

        return fd;
    }

    /*
    struct v4l2_streamparm streamparm;
memset(&streamparm, 0, sizeof(streamparm));
streamparm.type = V4L2_BUF_TYPE_VIDEO_CAPTURE;
streamparm.parm.capture.timeperframe.numerator = 1;
streamparm.parm.capture.timeperframe.denominator = 15; // 15 fps
ioctl(fd, VIDIOC_S_PARM, &streamparm);
     */
    public void setSpeed(SymbolLookup libc, Arena arena, int fd, int fr) throws Throwable {
        MemorySegment param = arena.allocate(v4l2_capture_streamparm);
        param.set(JAVA_INT, v4l2_capture_streamparm.byteOffset(groupElement("type")), V4L2_BUF_TYPE_VIDEO_CAPTURE);
        param.set(JAVA_INT,
                v4l2_capture_streamparm.byteOffset(groupElement("timeperframe"), groupElement("numerator")),
                1);
        param.set(JAVA_INT,
                v4l2_capture_streamparm.byteOffset(groupElement("timeperframe"), groupElement("denominator")),
                fr);
        int result = (int) ioctl.invoke(capturedErrno, fd, VIDIOC_S_PARM, param);
        if (result < 0) {
            Log.error("ioctl VIDIOC_S_PARM failed");
            printErrnoCode("setSpeed");
        } else {
            Log.info("speed set successfully!");
        }
    }

    public void setFormat(SymbolLookup libc, Arena arena, int fd, int format) throws Throwable {

        // Allocate and populate the v4l2_format structure
        MemorySegment fmt = arena.allocate(v4l2_format);
        fmt.set(JAVA_INT, v4l2_format.byteOffset(groupElement("type")), V4L2_BUF_TYPE_VIDEO_CAPTURE);
        fmt.set(JAVA_INT, v4l2_format.byteOffset(groupElement("fmt"),groupElement("pix"), groupElement("width")), width);
        fmt.set(JAVA_INT, v4l2_format.byteOffset(groupElement("fmt"),groupElement("pix"), groupElement("height")), height);
        fmt.set(JAVA_INT, v4l2_format.byteOffset(groupElement("fmt"),groupElement("pix"), groupElement("pixelformat")), format);
        fmt.set(JAVA_INT, v4l2_format.byteOffset(groupElement("fmt"),groupElement("pix"), groupElement("field")), V4L2_FIELD_NONE);

        int result = (int) ioctl.invoke(capturedErrno, fd, VIDIOC_S_FMT, fmt);

        if (result < 0) {
            Log.error("ioctl VIDIOC_S_FMT failed");
            this.printErrnoCode("setFormat");

        } else {
            Log.info("Format set successfully!");
        }
    }

    public int requestCaptureBuffers(int fd, Arena arena, SymbolLookup libc) throws Throwable {

        // Define v4l2_requestbuffers struct
        MemorySegment req = arena.allocate(v4l2_requestbuffers);

        // Set values
        req.set(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("count")), 4); // request 4 buffers
        req.set(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("type")), V4L2_BUF_TYPE_VIDEO_CAPTURE);
        req.set(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("memory")), V4L2_MEMORY_MMAP);
        req.set(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("capabilities")), 0);
        req.set(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("flags")), 0);

        int result = (int) ioctl.invoke(capturedErrno, fd, VIDIOC_REQBUFS, req);
        int count = -1;
        if (result < 0) {
            Log.error("VIDIOC_REQBUFS failed");
            this.printErrnoCode("requestCaptureBuffers");
        } else {
            count = req.get(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("count")));
            Log.verb("Requested MMAP buffers: " + count);
        }
        return count;
    }

    @Override
    public V4l2Substitute getV4l2Sub() {
        return new MmapV4l2Substitute(this);
    }

    @Override
    public HashMap<String, V4l2ExtControl> getMapOfControls() {
        if (controlMap == null) {
            Log.debug("Map is empty");
            try {
                var tmap = new HashMap<String, V4l2ExtControl>();
                Log.debug("Map is being filled...");

                MemorySegment q = arena.allocate(v4l2_query_ext_ctrl);
                int result;
                int n = 0;
                q.set(JAVA_INT, v4l2_query_ext_ctrl.byteOffset(groupElement("id")), V4L2_CTRL_FLAG_NEXT_CTRL);
                do {
                    Log.debug("invoke ioctl " + VIDIOC_QUERY_EXT_CTRL);

                    result = (int) ioctl.invoke(capturedErrno, videoDev, VIDIOC_QUERY_EXT_CTRL, q);
                    Log.debug("result is " + result);

                    if (result == 0) {
                        int id = q.get(JAVA_INT, v4l2_query_ext_ctrl.byteOffset(groupElement("id")));
                        int type = q.get(JAVA_INT, v4l2_query_ext_ctrl.byteOffset(groupElement("type")));
                        long max = q.get(JAVA_LONG, v4l2_query_ext_ctrl.byteOffset(groupElement("maximum")));
                        long min = q.get(JAVA_LONG, v4l2_query_ext_ctrl.byteOffset(groupElement("minimum")));
                        long step = q.get(JAVA_LONG, v4l2_query_ext_ctrl.byteOffset(groupElement("step")));
                        String name = q.getString(v4l2_query_ext_ctrl.byteOffset(groupElement("cname")));
                        //String name = "control:" + n++;
                        V4l2ExtControl x = new V4l2ExtControl(id, type, name, max, min, step);
                        tmap.put(x.getAname(), x);
                        id |= V4L2_CTRL_FLAG_NEXT_CTRL;
                        q.set(JAVA_INT, v4l2_query_ext_ctrl.byteOffset(groupElement("id")), id);
                        Log.debug("found " + x);
                    } else {
                        break;
                    }
                } while (true);
                controlMap = tmap;
            } catch (Throwable t) {
                Log.error("cant list v4l2 controls " + t.getMessage());
            }
        }
        return controlMap;
    }

    class V4l2Buffer {

        MemorySegment buf;
        MemorySegment mapped;
        private int bytesUsed;

        void set(String name, int value) {
            buf.set(JAVA_INT, v4l2_buffer.byteOffset(groupElement(name)), value);
        }

        int getInt(String name) {
            return buf.get(JAVA_INT, v4l2_buffer.byteOffset(groupElement(name)));
        }

        long getLong(String name) {
            return buf.get(JAVA_LONG, v4l2_buffer.byteOffset(groupElement(name)));
        }

        V4l2Buffer() {
            this(arena.allocate(v4l2_buffer));
        }

        V4l2Buffer(MemorySegment b) {
            buf = b;
        }

        int dq() throws Throwable {
            int res = (int) ioctl.invoke(capturedErrno, videoDev, VIDIOC_DQBUF, buf);
            return res;
        }

        int eq() throws Throwable {
            return (int) ioctl.invoke(capturedErrno, videoDev, VIDIOC_QBUF, buf);
        }

        int query() throws Throwable {
            return (int) ioctl.invoke(capturedErrno, videoDev, VIDIOC_QUERYBUF, buf);
        }

        private void unmap(MemorySegment s) throws Throwable {
            if (s == mapped) {
                long offset = getLong("m_offset");
                long length = getInt("length");
                int res;
                res = (int) Mmap.munmap.invoke(offset, (long) length);
                if (res != 0) {
                    Log.error("munmap failed");
                }

                mapped = null;
            }

        }

        void map(int length, long offset) throws Throwable {
            MemorySegment addr = (MemorySegment) Mmap.mmap.invoke(
                    MemorySegment.NULL, length, PROT_READ | PROT_WRITE, MAP_SHARED, videoDev, offset);
            Consumer<MemorySegment> cleanup = s -> {
                try {
                    unmap(s);
                } catch (Throwable e) {
                    Log.error("cant unmap");
                }
            };
            Log.info("mapped to " + addr.address());
            mapped = addr.reinterpret(length, arena, cleanup);
            Log.info("reinterp to " + mapped.address());

        }

        ByteBuffer asByteBuffer() {
            return (mapped == null) ? ByteBuffer.allocate(0) : mapped.asByteBuffer();
        }
    }

    V4l2Buffer scratchbuf = new V4l2Buffer();

    V4l2Buffer dqBuffer() throws Throwable {

        V4l2Buffer vbuf = scratchbuf;
        vbuf.set("type", V4L2_BUF_TYPE_VIDEO_CAPTURE);
        vbuf.set("memory", V4L2_MEMORY_MMAP);

        int res = vbuf.dq();
        if (res < 0) {
            throw new RuntimeException("VIDIOC_DQBUF failed");
        }
        long offset = vbuf.getLong("m_offset");
        int length = vbuf.getInt("length");
        int index = vbuf.getInt("index");
        int bytesused = vbuf.getInt("bytesused");
        if (bytesused == 0) {
            bytesused = length;
        }
        Log.verb("DQ'd index " + index + " offset = " + offset + " length= " + length + "bytesused= " + bytesused);
        var rbuff = buffers[index];
        rbuff.bytesUsed = bytesused;
        return rbuff;
    }

    V4l2Buffer mapBuffer(int fd, Arena arena, SymbolLookup libc, int index) throws Throwable {
        V4l2Buffer vbuf = new V4l2Buffer();
        vbuf.set("index", index);
        vbuf.set("type", V4L2_BUF_TYPE_VIDEO_CAPTURE);
        vbuf.set("memory", V4L2_MEMORY_MMAP);
        int res = vbuf.query();
        if (res < 0) {
            throw new RuntimeException("VIDIOC_QUERYBUF failed");
        }
        long offset = vbuf.getLong("m_offset");
        int length = vbuf.getInt("length");
        int rindex = vbuf.getInt("index");
        Log.verb("index " + index + " rindex " + rindex + " offset = " + offset + " length= " + length);
        vbuf.map(length, offset);
        enqueueBuffer(vbuf);
        return vbuf;
    }

    void unmapBuffer(long offset, long length) throws Throwable {

        int res = (int) Mmap.munmap.invoke(offset, (long) length);
        if (res != 0) {
            Log.error("munmap failed");
        }
    }

    public void stop() throws Throwable {

        Log.debug("stop streaming (if we are)");
        int res = (int) ioctl.invoke(capturedErrno, videoDev, VIDIOC_STREAMOFF, videoCapture);
        if (res < 0) {
            Log.error("VIDIOC_STREAMOFF failed");
        }

        Log.debug("close video device");

        res = (int) close.invoke(videoDev);
        if (res != 0) {
            System.err.println("close failed");
        }
    }

    public static void main(String[] args) {
        Log.setLevel(Log.VERB);
        String adev = "/dev/video0";
        if (args.length > 0) {
            adev = args[0];
        }
        try {
            var mmap = new MmapRead(adev) /*{
                @Override
                public int setup(int framerate, int format) throws Throwable {
                    // Define native methods
                    final int O_RDWR = 2;

                    Log.debug("in fake setup()");

                    Log.debug("common functions allocated");

                    MemorySegment devName = arena.allocateFrom(path.toString());

                    int fd = (int) open.invoke(devName, O_RDWR);
                    if (fd < 0) {
                        Log.error("Failed to open video device");
                        return fd;
                    }
                    videoDev = fd;
                    Log.debug("opened " + path);

                    return fd;
                }

            };*/;
            mmap.getMapOfControls();
        } catch (Throwable t) {
            Log.error("cant open " + adev);
            t.printStackTrace();
        }
    }

    public int getBasicV4l2Control(int cont) {
        int ret = -1;
        Log.info("getting v4l2 value for " + (cont - V4L2_CID_BASE));
        try {
            MemorySegment ctrl = arena.allocate(v4l2_control);
            ctrl.set(JAVA_INT, v4l2_control.byteOffset(groupElement("id")), cont);

            int rc = (int) ioctl.invoke(capturedErrno, videoDev, VIDIOC_G_CTRL, ctrl);

            if (rc < 0) {
                throw new IOException("VIDIOC_G_CTRL failed");
            }
            ret = ctrl.get(JAVA_INT, v4l2_control.byteOffset(groupElement("value")));

        } catch (Throwable ex) {
            Log.error("can't get value for v4l2ctl " + (cont - V4L2_CID_BASE) + " because " + ex.getMessage());
        }
        return ret;
    }

    public void setBasicV4l2Control(int cont, int value) {
        Log.info("setting v4l2 value for " + (cont - V4L2_CID_BASE) + " to " + value);

        try {
            MemorySegment ctrl = arena.allocate(v4l2_control);

            ctrl.set(JAVA_INT, v4l2_control.byteOffset(groupElement("id")), cont);
            ctrl.set(JAVA_INT, v4l2_control.byteOffset(groupElement("value")), value);

            int rc = (int) ioctl.invoke(capturedErrno, videoDev, VIDIOC_S_CTRL, ctrl);

            if (rc < 0) {
                throw new IOException("VIDIOC_S_CTRL failed");
            }
        } catch (Throwable ex) {
            Log.error("can't set value for v4l2ctl " + (cont - V4L2_CID_BASE) + " because " + ex.getMessage());
        }
    }
}
