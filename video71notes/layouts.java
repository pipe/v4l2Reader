import java.lang.foreign.*;
import java.lang.invoke.VarHandle;

import static java.lang.foreign.ValueLayout.*;

public final class V4L2Layouts {

    public static final int VIDEO_MAX_PLANES = 8;

    // struct v4l2_plane_pix_format (20 bytes, packed)
    public static final StructLayout V4L2_PLANE_PIX_FORMAT = MemoryLayout.structLayout(
            JAVA_INT.withName("sizeimage"),
            JAVA_INT.withName("bytesperline"),
            MemoryLayout.sequenceLayout(6, JAVA_SHORT).withName("reserved")
    ).withName("v4l2_plane_pix_format");

    // struct v4l2_pix_format_mplane (192 bytes, packed)
    public static final StructLayout V4L2_PIX_FORMAT_MPLANE = MemoryLayout.structLayout(
            JAVA_INT.withName("width"),
            JAVA_INT.withName("height"),
            JAVA_INT.withName("pixelformat"),
            JAVA_INT.withName("field"),
            JAVA_INT.withName("colorspace"),
            MemoryLayout.sequenceLayout(VIDEO_MAX_PLANES, V4L2_PLANE_PIX_FORMAT).withName("plane_fmt"),
            JAVA_BYTE.withName("num_planes"),
            JAVA_BYTE.withName("flags"),
            // Anonymous union { __u8 ycbcr_enc; __u8 hsv_enc; }
            MemoryLayout.unionLayout(
                    JAVA_BYTE.withName("ycbcr_enc"),
                    JAVA_BYTE.withName("hsv_enc")
            ).withName("enc"),
            JAVA_BYTE.withName("quantization"),
            JAVA_BYTE.withName("xfer_func"),
            MemoryLayout.sequenceLayout(7, JAVA_BYTE).withName("reserved")
    ).withName("v4l2_pix_format_mplane");

    // Outer struct v4l2_format (208 bytes on 64-bit Linux)
    // Required when passing pix_mp to ioctl(fd, VIDIOC_S_FMT, &fmt)
    public static final StructLayout V4L2_FORMAT = MemoryLayout.structLayout(
            JAVA_INT.withName("type"),
            MemoryLayout.paddingLayout(4), // 8-byte alignment for union on 64-bit platforms
            MemoryLayout.unionLayout(
                    V4L2_PIX_FORMAT_MPLANE.withName("pix_mp"),
                    MemoryLayout.sequenceLayout(200, JAVA_BYTE).withName("raw_data")
            ).withName("fmt")
    ).withName("v4l2_format");

    // VarHandles for direct field access on V4L2_PIX_FORMAT_MPLANE
    public static final VarHandle VH_WIDTH =
            V4L2_PIX_FORMAT_MPLANE.varHandle(MemoryLayout.PathElement.groupElement("width"));
    public static final VarHandle VH_HEIGHT =
            V4L2_PIX_FORMAT_MPLANE.varHandle(MemoryLayout.PathElement.groupElement("height"));
    public static final VarHandle VH_PIXELFORMAT =
            V4L2_PIX_FORMAT_MPLANE.varHandle(MemoryLayout.PathElement.groupElement("pixelformat"));
    public static final VarHandle VH_FIELD =
            V4L2_PIX_FORMAT_MPLANE.varHandle(MemoryLayout.PathElement.groupElement("field"));
    public static final VarHandle VH_NUM_PLANES =
            V4L2_PIX_FORMAT_MPLANE.varHandle(MemoryLayout.PathElement.groupElement("num_planes"));

    // Indexed VarHandles for plane_fmt[i].sizeimage and plane_fmt[i].bytesperline
    public static final VarHandle VH_PLANE_SIZEIMAGE =
            V4L2_PIX_FORMAT_MPLANE.varHandle(
                    MemoryLayout.PathElement.groupElement("plane_fmt"),
                    MemoryLayout.PathElement.sequenceElement(),
                    MemoryLayout.PathElement.groupElement("sizeimage")
            );
    public static final VarHandle VH_PLANE_BYTESPERLINE =
            V4L2_PIX_FORMAT_MPLANE.varHandle(
                    MemoryLayout.PathElement.groupElement("plane_fmt"),
                    MemoryLayout.PathElement.sequenceElement(),
                    MemoryLayout.PathElement.groupElement("bytesperline")
            );

    public static int fourcc(char a, char b, char c, char d) {
        return (a & 0xFF) | ((b & 0xFF) << 8) | ((c & 0xFF) << 16) | ((d & 0xFF) << 24);
    }

    private V4L2Layouts() {}
}


