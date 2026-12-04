import java.lang.foreign.*;
import java.lang.invoke.VarHandle;

import static java.lang.foreign.ValueLayout.*;

public final class V4L2FormatLayout {

    public static final int VIDEO_MAX_PLANES = 8;

    // --- Sub-layouts used inside union fmt ---

    // struct v4l2_pix_format (48 bytes)
    public static final StructLayout V4L2_PIX_FORMAT = MemoryLayout.structLayout(
            JAVA_INT.withName("width"),
            JAVA_INT.withName("height"),
            JAVA_INT.withName("pixelformat"),
            JAVA_INT.withName("field"),
            JAVA_INT.withName("bytesperline"),
            JAVA_INT.withName("sizeimage"),
            JAVA_INT.withName("colorspace"),
            JAVA_INT.withName("priv"),
            JAVA_INT.withName("flags"),
            MemoryLayout.unionLayout(
                    JAVA_INT.withName("ycbcr_enc"),
                    JAVA_INT.withName("hsv_enc")
            ).withName("enc"),
            JAVA_INT.withName("quantization"),
            JAVA_INT.withName("xfer_func")
    ).withName("v4l2_pix_format");

    // struct v4l2_plane_pix_format (20 bytes)
    public static final StructLayout V4L2_PLANE_PIX_FORMAT = MemoryLayout.structLayout(
            JAVA_INT.withName("sizeimage"),
            JAVA_INT.withName("bytesperline"),
            MemoryLayout.sequenceLayout(6, JAVA_SHORT).withName("reserved")
    ).withName("v4l2_plane_pix_format");

    // struct v4l2_pix_format_mplane (192 bytes)
    public static final StructLayout V4L2_PIX_FORMAT_MPLANE = MemoryLayout.structLayout(
            JAVA_INT.withName("width"),
            JAVA_INT.withName("height"),
            JAVA_INT.withName("pixelformat"),
            JAVA_INT.withName("field"),
            JAVA_INT.withName("colorspace"),
            MemoryLayout.sequenceLayout(VIDEO_MAX_PLANES, V4L2_PLANE_PIX_FORMAT).withName("plane_fmt"),
            JAVA_BYTE.withName("num_planes"),
            JAVA_BYTE.withName("flags"),
            MemoryLayout.unionLayout(
                    JAVA_BYTE.withName("ycbcr_enc"),
                    JAVA_BYTE.withName("hsv_enc")
            ).withName("enc"),
            JAVA_BYTE.withName("quantization"),
            JAVA_BYTE.withName("xfer_func"),
            MemoryLayout.sequenceLayout(7, JAVA_BYTE).withName("reserved")
    ).withName("v4l2_pix_format_mplane");

    // struct v4l2_rect (16 bytes)
    public static final StructLayout V4L2_RECT = MemoryLayout.structLayout(
            JAVA_INT.withName("left"),
            JAVA_INT.withName("top"),
            JAVA_INT.withName("width"),
            JAVA_INT.withName("height")
    ).withName("v4l2_rect");

    // struct v4l2_window (56 bytes on 64-bit: forces 8-byte alignment of union fmt)
    public static final StructLayout V4L2_WINDOW = MemoryLayout.structLayout(
            V4L2_RECT.withName("w"),
            JAVA_INT.withName("field"),
            JAVA_INT.withName("chromakey"),
            ADDRESS.withName("clips"),        // struct v4l2_clip *
            JAVA_INT.withName("clipcount"),
            MemoryLayout.paddingLayout(4),    // 8-byte alignment for bitmap pointer
            ADDRESS.withName("bitmap"),       // void *
            JAVA_BYTE.withName("global_alpha"),
            MemoryLayout.sequenceLayout(7, JAVA_BYTE).withName("padding")
    ).withName("v4l2_window");

    // struct v4l2_vbi_format (44 bytes)
    public static final StructLayout V4L2_VBI_FORMAT = MemoryLayout.structLayout(
            JAVA_INT.withName("sampling_rate"),
            JAVA_INT.withName("offset"),
            JAVA_INT.withName("samples_per_line"),
            JAVA_INT.withName("sample_format"),
            MemoryLayout.sequenceLayout(2, JAVA_INT).withName("start"),
            MemoryLayout.sequenceLayout(2, JAVA_INT).withName("count"),
            JAVA_INT.withName("flags"),
            MemoryLayout.sequenceLayout(2, JAVA_INT).withName("reserved")
    ).withName("v4l2_vbi_format");

    // struct v4l2_sliced_vbi_format (112 bytes)
    public static final StructLayout V4L2_SLICED_VBI_FORMAT = MemoryLayout.structLayout(
            JAVA_SHORT.withName("service_set"),
            MemoryLayout.sequenceLayout(2, MemoryLayout.sequenceLayout(24, JAVA_SHORT)).withName("service_lines"),
            MemoryLayout.paddingLayout(2), // 4-byte alignment for io_size
            JAVA_INT.withName("io_size"),
            MemoryLayout.sequenceLayout(2, JAVA_INT).withName("reserved")
    ).withName("v4l2_sliced_vbi_format");

    // struct v4l2_sdr_format (32 bytes)
    public static final StructLayout V4L2_SDR_FORMAT = MemoryLayout.structLayout(
            JAVA_INT.withName("pixelformat"),
            JAVA_INT.withName("buffersize"),
            MemoryLayout.sequenceLayout(24, JAVA_BYTE).withName("reserved")
    ).withName("v4l2_sdr_format");

    // struct v4l2_meta_format (8 bytes)
    public static final StructLayout V4L2_META_FORMAT = MemoryLayout.structLayout(
            JAVA_INT.withName("dataformat"),
            JAVA_INT.withName("buffersize")
    ).withName("v4l2_meta_format");

    // --- Top-level struct v4l2_format (208 bytes on 64-bit Linux) ---
    public static final StructLayout V4L2_FORMAT = MemoryLayout.structLayout(
            JAVA_INT.withName("type"),
            MemoryLayout.paddingLayout(4), // Aligns union fmt to 8-byte boundary
            MemoryLayout.unionLayout(
                    V4L2_PIX_FORMAT.withName("pix"),
                    V4L2_PIX_FORMAT_MPLANE.withName("pix_mp"),
                    V4L2_WINDOW.withName("win"),
                    V4L2_VBI_FORMAT.withName("vbi"),
                    V4L2_SLICED_VBI_FORMAT.withName("sliced"),
                    V4L2_SDR_FORMAT.withName("sdr"),
                    V4L2_META_FORMAT.withName("meta"),
                    MemoryLayout.sequenceLayout(200, JAVA_BYTE).withName("raw_data")
            ).withName("fmt")
    ).withName("v4l2_format");

    // --- Common V4L2 Buffer Type Constants ---
    public static final int V4L2_BUF_TYPE_VIDEO_CAPTURE = 1;
    public static final int V4L2_BUF_TYPE_VIDEO_OUTPUT = 2;
    public static final int V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE = 9;
    public static final int V4L2_BUF_TYPE_VIDEO_OUTPUT_MPLANE = 10;

    // --- Direct VarHandles on V4L2_FORMAT ---
    public static final VarHandle VH_TYPE =
            V4L2_FORMAT.varHandle(MemoryLayout.PathElement.groupElement("type"));

    public static final VarHandle VH_PIX_MP_WIDTH = V4L2_FORMAT.varHandle(
            MemoryLayout.PathElement.groupElement("fmt"),
            MemoryLayout.PathElement.groupElement("pix_mp"),
            MemoryLayout.PathElement.groupElement("width")
    );
    public static final VarHandle VH_PIX_MP_HEIGHT = V4L2_FORMAT.varHandle(
            MemoryLayout.PathElement.groupElement("fmt"),
            MemoryLayout.PathElement.groupElement("pix_mp"),
            MemoryLayout.PathElement.groupElement("height")
    );
    public static final VarHandle VH_PIX_MP_PIXELFORMAT = V4L2_FORMAT.varHandle(
            MemoryLayout.PathElement.groupElement("fmt"),
            MemoryLayout.PathElement.groupElement("pix_mp"),
            MemoryLayout.PathElement.groupElement("pixelformat")
    );
    public static final VarHandle VH_PIX_MP_FIELD = V4L2_FORMAT.varHandle(
            MemoryLayout.PathElement.groupElement("fmt"),
            MemoryLayout.PathElement.groupElement("pix_mp"),
            MemoryLayout.PathElement.groupElement("field")
    );
    public static final VarHandle VH_PIX_MP_NUM_PLANES = V4L2_FORMAT.varHandle(
            MemoryLayout.PathElement.groupElement("fmt"),
            MemoryLayout.PathElement.groupElement("pix_mp"),
            MemoryLayout.PathElement.groupElement("num_planes")
    );
    public static final VarHandle VH_PIX_MP_PLANE_SIZEIMAGE = V4L2_FORMAT.varHandle(
            MemoryLayout.PathElement.groupElement("fmt"),
            MemoryLayout.PathElement.groupElement("pix_mp"),
            MemoryLayout.PathElement.groupElement("plane_fmt"),
            MemoryLayout.PathElement.sequenceElement(),
            MemoryLayout.PathElement.groupElement("sizeimage")
    );

    // Byte offset of the fmt union (always 8 on 64-bit Linux)
    public static final long FMT_UNION_OFFSET =
            V4L2_FORMAT.byteOffset(MemoryLayout.PathElement.groupElement("fmt"));

    // Helper to extract a typed slice of the union (e.g., V4L2_PIX_FORMAT_MPLANE)
    public static MemorySegment sliceUnion(MemorySegment v4l2FormatSeg, StructLayout memberLayout) {
        return v4l2FormatSeg.asSlice(FMT_UNION_OFFSET, memberLayout.byteSize());
    }

    private V4L2FormatLayout() {}
}


