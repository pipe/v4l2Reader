/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package pe.pi.v4l2reader;

import com.phono.srtplight.Log;
import java.lang.foreign.Arena;
import static java.lang.foreign.MemoryLayout.PathElement.groupElement;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static pe.pi.v4l2reader.V4l2Ioctls.VIDIOC_REQBUFS;
import static pe.pi.v4l2reader.V4l2Structs.V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE;
import static pe.pi.v4l2reader.V4l2Structs.V4L2_MEMORY_DMABUF;
import static pe.pi.v4l2reader.V4l2Structs.v4l2_requestbuffers;

/**
 *
 * @author thp
 */
public class DMARead extends MmapRead {

    public DMARead(String dev, int w, int h, int rate, int fmt) throws Throwable {
        super(dev, w, h, rate, fmt);
    }

    private DMARead(String adev) throws Throwable {
        super(adev);
    }

    @Override
    public void setFormat(SymbolLookup libc, Arena arena, int fd, int format) throws Throwable {

        // Allocate and populate the v4l2_format structure
        MemorySegment fmt = arena.allocate(v4l2_format);
        fmt.set(JAVA_INT, v4l2_format.byteOffset(groupElement("type")), V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE);
        fmt.set(JAVA_INT, v4l2_format.byteOffset(groupElement("fmt"),groupElement("pix_mp"), groupElement("width")), width);
        fmt.set(JAVA_INT, v4l2_format.byteOffset(groupElement("fmt"),groupElement("pix_mp"), groupElement("height")), height);
        fmt.set(JAVA_INT, v4l2_format.byteOffset(groupElement("fmt"),groupElement("pix_mp"), groupElement("pixelformat")), format);
        fmt.set(JAVA_INT, v4l2_format.byteOffset(groupElement("fmt"),groupElement("pix_mp"), groupElement("field")), V4L2_FIELD_NONE);
        fmt.set(JAVA_INT, v4l2_format.byteOffset(groupElement("fmt"),groupElement("pix_mp"), groupElement("num_planes")), 1);

        int result = (int) ioctl.invoke(capturedErrno, fd, VIDIOC_S_FMT, fmt);

        if (result < 0) {
            Log.error("ioctl VIDIOC_S_FMT failed");
            this.printErrnoCode("setFormat");

        } else {
            Log.info("Format set successfully!");
        }
    }

    @Override
    public int requestCaptureBuffers(int fd, Arena arena, SymbolLookup libc) throws Throwable {

        // Define v4l2_requestbuffers struct
        MemorySegment req = arena.allocate(v4l2_requestbuffers);

        // Set values
        /*
            req.count = BUFFER_COUNT;
    req.type = V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE;
    req.memory = V4L2_MEMORY_DMABUF;

         */
        req.set(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("count")), 3); // request 4 buffers
        req.set(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("type")), V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE);
        req.set(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("memory")), V4L2_MEMORY_DMABUF);
        req.set(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("capabilities")), 0);
        req.set(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("flags")), 0);

        int result = (int) ioctl.invoke(capturedErrno, fd, VIDIOC_REQBUFS, req);
        int count = -1;
        if (result < 0) {
            Log.error("VIDIOC_REQBUFS failed");
            this.printErrnoCode("request DMA CaptureBuffers");
        } else {
            count = req.get(JAVA_INT, v4l2_requestbuffers.byteOffset(groupElement("count")));
            Log.verb("Requested MMAP buffers: " + count);
        }
        return count;

    }

    public static void main(String[] args) {
        Log.setLevel(Log.VERB);
        String adev = "/dev/video0";
        if (args.length > 0) {
            adev = args[0];
        }
        try {
            var mmap = new DMARead(adev);
            mmap.getMapOfControls();
        } catch (Throwable t) {
            Log.error("cant open " + adev);
            t.printStackTrace();
        }
    }
}
