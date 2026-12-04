/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package pe.pi.v4l2reader;

import java.lang.foreign.GroupLayout;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.StructLayout;
import java.lang.foreign.ValueLayout;
import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;
import static java.lang.foreign.ValueLayout.JAVA_SHORT;
import pe.pi.v4l2reader.mediaApi.mediaAPI;

/**
 *
 * @author thp
 */
public class V4l2Structs {

    public static final int VIDEO_MAX_PLANES = 8;

    final static int V4L2_BUF_TYPE_VIDEO_CAPTURE = 1;
    final static int V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE = 9;
    final static int V4L2_FIELD_NONE = 1;
    final static int V4L2_PIX_FMT_NV12 = 0x3231564E; // 'NV12'
    final static int V4L2_PIX_FMT_YUYV = 0x56595559;
    static final int V4L2_PIX_FMT_MJPEG = (int) 1196444237L;
    static final int V4L2_PIX_FMT_JPEG = (int) 1195724874L;
    static final int V4L2_PIX_FMT_H264 = (int) 875967048L;

    static final int V4L2_CID_BASE = 0x00980900;
    static final int V4L2_CID_BRIGHTNESS = (V4L2_CID_BASE + 0);
    static final int V4L2_CID_CONTRAST = (V4L2_CID_BASE + 1);
    static final int V4L2_CID_SATURATION = (V4L2_CID_BASE + 2);
    static final int V4L2_CID_HUE = (V4L2_CID_BASE + 3);
    static final int V4L2_CID_BLACK_LEVEL = (V4L2_CID_BASE + 11);/* Deprecated */
    static final int V4L2_CID_AUTO_WHITE_BALANCE = (V4L2_CID_BASE + 12);
    static final int V4L2_CID_DO_WHITE_BALANCE = (V4L2_CID_BASE + 13);
    static final int V4L2_CID_GAMMA = (V4L2_CID_BASE + 16);
    // static final int V4L2_CID_EXPOSURE = (V4L2_CID_BASE + 17);
    static final int V4L2_CID_AUTOGAIN = (V4L2_CID_BASE + 18);
    static final int V4L2_CID_GAIN = (V4L2_CID_BASE + 19);
    static final int V4L2_CID_WHITE_BALANCE_TEMPERATURE = (V4L2_CID_BASE + 26);
    static final int V4L2_CID_AE = 0x009a0901; // cheating....
    static final int V4L2_ISP_AE_ROI = 0x00f0f025; // really cheating
    static final int V4L2_CID_EXPOSURE = 0x009a0902; // likewise...
    static final int V4L2_CTRL_MAX_DIMS = (4);
    static final int V4L2_CTRL_FLAG_NEXT_CTRL = 0x80000000;

    // struct v4l2_control {
    //     __u32 id;
    //     __s32 value;
    // };
    final static int V4L2_MEMORY_MMAP = 1;
    final static int V4L2_MEMORY_DMABUF = 4;

    public static final StructLayout V4L2_PLANE_PIX_FORMAT = MemoryLayout.structLayout(
            JAVA_INT.withName("sizeimage"),
            JAVA_INT.withName("bytesperline"),
            MemoryLayout.sequenceLayout(6, JAVA_SHORT).withName("reserved")
    ).withName("v4l2_plane_pix_format");

    final public static GroupLayout v4l2_pix_format = MemoryLayout.structLayout(
            JAVA_INT.withName("width"),
            JAVA_INT.withName("height"),
            JAVA_INT.withName("pixelformat"),
            JAVA_INT.withName("field"),
            JAVA_INT.withName("bytesperline"),
            JAVA_INT.withName("sizeimage"),
            JAVA_INT.withName("colorspace"),
            JAVA_INT.withName("priv"),
            JAVA_INT.withName("flags"),
            JAVA_INT.withName("ycbcr_enc"),
            JAVA_INT.withName("quantization"),
            JAVA_INT.withName("xfer_func")
    );
    final public static GroupLayout v4l2_pix_format_mplane = MemoryLayout.structLayout(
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
    );
    public static GroupLayout v4l2_requestbuffers = MemoryLayout.structLayout(
            JAVA_INT.withName("count"),
            JAVA_INT.withName("type"),
            JAVA_INT.withName("memory"),
            JAVA_INT.withName("capabilities"),
            JAVA_INT.withName("flags")// lie - last 3 bytes are reserved.
    );
    public static GroupLayout v4l2_buffer = MemoryLayout.structLayout(
            JAVA_INT.withName("index"),
            JAVA_INT.withName("type"),
            JAVA_INT.withName("bytesused"),
            JAVA_INT.withName("flags"),
            JAVA_INT.withName("field"),
            MemoryLayout.paddingLayout(4),
            MemoryLayout.structLayout(JAVA_LONG, JAVA_LONG).withName("timestamp"),
            MemoryLayout.structLayout(JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT).withName("timecode"),
            JAVA_INT.withName("sequence"),
            JAVA_INT.withName("memory"),
            JAVA_LONG.withName("m_offset"),
            JAVA_INT.withName("length"),
            JAVA_INT.withName("reserved2"),
            JAVA_INT.withName("reserved")
    );
    public static GroupLayout v4l2_format = MemoryLayout.structLayout(
            JAVA_INT.withName("type"),
            MemoryLayout.paddingLayout(4), // Align union to 8 bytes
            MemoryLayout.unionLayout(
                    v4l2_pix_format.withName("pix"),
                    v4l2_pix_format_mplane.withName("pix_mp"),
                    /*V4L2_WINDOW.withName("win"),
                    V4L2_VBI_FORMAT.withName("vbi"),
                    V4L2_SLICED_VBI_FORMAT.withName("sliced"),
                    V4L2_SDR_FORMAT.withName("sdr"),
                    V4L2_META_FORMAT.withName("meta"),*/
                    MemoryLayout.sequenceLayout(200, JAVA_BYTE).withName("raw_data")
            ).withName("fmt")
    );

    /*
    struct v4l2_fract {
        __u32   numerator;
        __u32   denominator;
};
     */
 /*  
    struct v4l2_streamparm {
        __u32    type;                  // enum v4l2_buf_type
        union {
                struct v4l2_captureparm capture;
                struct v4l2_outputparm  output;
                __u8    raw_data[200];  // user-defined 
        } parm;
};
    struct v4l2_captureparm {
        __u32              capability;    //  Supported modes 
        __u32              capturemode;   //  Current mode 
        struct v4l2_fract  timeperframe;  //  Time per frame in seconds 
        __u32              extendedmode;  //  Driver-specific extensions 
        __u32              readbuffers;   //  # of buffers for read 
        __u32              reserved[4];
};
     */
    final public static GroupLayout v4l2_fract = MemoryLayout.structLayout(
            JAVA_INT.withName("numerator"),
            JAVA_INT.withName("denominator")
    );
    public static GroupLayout v4l2_capture_streamparm = MemoryLayout.structLayout(
            JAVA_INT.withName("type"),
            JAVA_INT.withName("capability"),
            JAVA_INT.withName("capturemode"),
            v4l2_fract.withName("timeperframe"),
            JAVA_INT.withName("extendedmode"),
            JAVA_INT.withName("readbuffers"),
            MemoryLayout.paddingLayout(16),// reserved
            MemoryLayout.paddingLayout(200)// reserved
    );
    // struct v4l2_control {
    //     __u32 id;
    //     __s32 value;
    // };

    public static final GroupLayout v4l2_control
            = MemoryLayout.structLayout(
                    JAVA_INT.withName("id"),
                    JAVA_INT.withName("value"));

    /* struct v4l2_query_ext_ctrl {
        __u32                id;
        __u32                type;
        char                 name[32];
        __s64                minimum;
        __s64                maximum;
        __u64                step;
        __s64                default_value;
        __u32                flags;
        __u32                elem_size;
        __u32                elems;
        __u32                nr_of_dims;
        __u32                dims[V4L2_CTRL_MAX_DIMS];
        __u32                reserved[32];
     */
    public static final GroupLayout v4l2_query_ext_ctrl
            = MemoryLayout.structLayout(
                    JAVA_INT.withName("id"),
                    JAVA_INT.withName("type"),
                    MemoryLayout.sequenceLayout(32, ValueLayout.JAVA_BYTE).withName("cname"),
                    JAVA_LONG.withName("minimum"),
                    JAVA_LONG.withName("maximum"),
                    JAVA_LONG.withName("step"),
                    JAVA_LONG.withName("default_value"),
                    JAVA_INT.withName("flags"),
                    JAVA_INT.withName("elem_size"),
                    JAVA_INT.withName("elems"),
                    JAVA_INT.withName("nr_of_dims"),
                    MemoryLayout.sequenceLayout(V4L2_CTRL_MAX_DIMS, ValueLayout.JAVA_INT).withName("dims"),
                    MemoryLayout.paddingLayout(32 * 4)); // reserved

    /* 
    struct uvc_xu_control_query {
        __u8 unit;
        __u8 selector;
        __u8 query;             // Video Class-Specific Request Code, 
                                // defined in linux/usb/video.h A.8.  
        __u16 size;
        __u8 *data;
        };
     */
    public static final GroupLayout uvc_xu_control_query = MemoryLayout.structLayout(
            JAVA_BYTE.withName("unit"),
            JAVA_BYTE.withName("selector"),
            JAVA_BYTE.withName("query"),
            MemoryLayout.paddingLayout(1), // Align __u16 to 2 bytes
            JAVA_SHORT.withName("size"),
            MemoryLayout.paddingLayout(2), // Align pointer to 2 bytes
            ADDRESS.withName("data"));
};
