try (Arena arena = Arena.ofConfined()) {
    // Allocates 208 zero-initialized bytes
    MemorySegment fmtSeg = arena.allocate(V4L2FormatLayout.V4L2_FORMAT);

    // Set type and multi-planar format fields directly via nested VarHandles
    V4L2FormatLayout.VH_TYPE.set(fmtSeg, 0L, V4L2FormatLayout.V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE);
    V4L2FormatLayout.VH_PIX_MP_WIDTH.set(fmtSeg, 0L, 1920);
    V4L2FormatLayout.VH_PIX_MP_HEIGHT.set(fmtSeg, 0L, 1080);
    V4L2FormatLayout.VH_PIX_MP_PIXELFORMAT.set(fmtSeg, 0L, ('N') | ('V' << 8) | ('1' << 16) | ('2' << 24));
    V4L2FormatLayout.VH_PIX_MP_FIELD.set(fmtSeg, 0L, 1); // V4L2_FIELD_NONE
    V4L2FormatLayout.VH_PIX_MP_NUM_PLANES.set(fmtSeg, 0L, (byte) 1);

    // Pass fmtSeg to ioctl(fd, VIDIOC_S_FMT, fmtSeg) ...

    // Read back negotiated plane 0 buffer size
    int plane0Size = (int) V4L2FormatLayout.VH_PIX_MP_PLANE_SIZEIMAGE.get(fmtSeg, 0L, 0L);
}



