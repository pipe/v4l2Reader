#include <errno.h>
#include <fcntl.h>
#include <linux/dma-buf.h>
#include <linux/dma-heap.h>
#include <linux/videodev2.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/mman.h>
#include <unistd.h>

#define VIDEO_DEV "/dev/video71"
// Check `ls /dev/dma_heap/` on your VIM4 (common: system, system-uncached, heap-codecmm)
#define DMA_HEAP_PATH "/dev/dma_heap/system-uncached"
#define BUFFER_COUNT 4
#define WIDTH 1920
#define HEIGHT 1080
#define PIXEL_FORMAT V4L2_PIX_FMT_NV12

struct dmabuf_slot {
    int fd;
    size_t size;
    void *mapped_ptr; // Optional: only needed if CPU reads the frame
};

static int xioctl(int fh, unsigned long request, void *arg) {
    int r;
    do {
        r = ioctl(fh, request, arg);
    } while (r == -1 && errno == EINTR);
    return r;
}

// Allocate a DMA-BUF file descriptor from the Linux DMA-Heap
static int alloc_dmabuf(int heap_fd, size_t size) {
    struct dma_heap_allocation_data alloc = {0};
    alloc.len = size;
    alloc.fd_flags = O_RDWR | O_CLOEXEC;

    if (xioctl(heap_fd, DMA_HEAP_IOCTL_ALLOC, &alloc) < 0) {
        perror("DMA_HEAP_IOCTL_ALLOC failed");
        return -1;
    }
    return alloc.fd;
}

int main(void) {
    int v4l2_fd = open(VIDEO_DEV, O_RDWR | O_NONBLOCK);
    if (v4l2_fd < 0) {
        perror("Failed to open video device");
        return 1;
    }

    int heap_fd = open(DMA_HEAP_PATH, O_RDWR | O_CLOEXEC);
    if (heap_fd < 0) {
        perror("Failed to open dma_heap");
        close(v4l2_fd);
        return 1;
    }

    // 1. Negotiate Multi-Planar Format (Must happen BEFORE VIDIOC_REQBUFS)
    struct v4l2_format fmt = {0};
    fmt.type = V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE;
    fmt.fmt.pix_mp.width = WIDTH;
    fmt.fmt.pix_mp.height = HEIGHT;
    fmt.fmt.pix_mp.pixelformat = PIXEL_FORMAT;
    fmt.fmt.pix_mp.field = V4L2_FIELD_NONE;
    fmt.fmt.pix_mp.num_planes = 1; // NV12 single-fd contiguous planes

    if (xioctl(v4l2_fd, VIDIOC_S_FMT, &fmt) < 0) {
        perror("VIDIOC_S_FMT failed");
        goto cleanup;
    }

    size_t plane_size = fmt.fmt.pix_mp.plane_fmt[0].sizeimage;
    printf("Negotiated %dx%d, required buffer size: %zu bytes\n",
           fmt.fmt.pix_mp.width, fmt.fmt.pix_mp.height, plane_size);

    // 2. Request V4L2 Buffer Slots in DMABUF Mode
    struct v4l2_requestbuffers req = {0}; // Zeroing `reserved` avoids EINVAL
    req.count = BUFFER_COUNT;
    req.type = V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE;
    req.memory = V4L2_MEMORY_DMABUF;

    if (xioctl(v4l2_fd, VIDIOC_REQBUFS, &req) < 0) {
        perror("VIDIOC_REQBUFS failed");
        goto cleanup;
    }
    printf("Allocated %u V4L2 DMABUF slots\n", req.count);

    // 3. Allocate DMA-BUFs from Heap & Queue Them into V4L2
    struct dmabuf_slot buffers[BUFFER_COUNT] = {0};
    for (uint32_t i = 0; i < req.count; i++) {
        buffers[i].size = plane_size;
        buffers[i].fd = alloc_dmabuf(heap_fd, plane_size);
        if (buffers[i].fd < 0) {
            goto cleanup;
        }

        // Optional: mmap the dmabuf if your CPU needs to inspect pixels
        buffers[i].mapped_ptr = mmap(NULL, plane_size, PROT_READ | PROT_WRITE,
                                     MAP_SHARED, buffers[i].fd, 0);

        struct v4l2_buffer buf = {0};
        struct v4l2_plane planes[1] = {0};

        buf.type = V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE;
        buf.memory = V4L2_MEMORY_DMABUF;
        buf.index = i;
        buf.length = 1; // Number of planes
        buf.m.planes = planes;

        // Pass the DMA-BUF fd into the plane struct
        planes[0].m.fd = buffers[i].fd;
        planes[0].length = plane_size;

        if (xioctl(v4l2_fd, VIDIOC_QBUF, &buf) < 0) {
            perror("VIDIOC_QBUF failed");
            goto cleanup;
        }
    }

    // 4. Start Streaming
    enum v4l2_buf_type type = V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE;
    if (xioctl(v4l2_fd, VIDIOC_STREAMON, &type) < 0) {
        perror("VIDIOC_STREAMON failed");
        goto cleanup;
    }

    printf("Streaming started successfully!\n");

    // --- Capture Loop (Example: grab 1 frame) ---
    fd_set fds;
    FD_ZERO(&fds);
    FD_SET(v4l2_fd, &fds);
    struct timeval tv = {.tv_sec = 2, .tv_usec = 0};

    if (select(v4l2_fd + 1, &fds, NULL, NULL, &tv) > 0) {
        struct v4l2_buffer buf = {0};
        struct v4l2_plane planes[1] = {0};
        buf.type = V4L2_BUF_TYPE_VIDEO_CAPTURE_MPLANE;
        buf.memory = V4L2_MEMORY_DMABUF;
        buf.length = 1;
        buf.m.planes = planes;

        if (xioctl(v4l2_fd, VIDIOC_DQBUF, &buf) == 0) {
            printf("Captured frame in buffer %u (%u bytes)\n",
                   buf.index, planes[0].bytesused);

            // If reading via CPU mmap, bracket access with DMA_BUF_IOCTL_SYNC
            struct dma_buf_sync sync = {0};
            sync.flags = DMA_BUF_SYNC_START | DMA_BUF_SYNC_READ;
            ioctl(buffers[buf.index].fd, DMA_BUF_IOCTL_SYNC, &sync);

            // [Read frame data from buffers[buf.index].mapped_ptr here]

            sync.flags = DMA_BUF_SYNC_END | DMA_BUF_SYNC_READ;
            ioctl(buffers[buf.index].fd, DMA_BUF_IOCTL_SYNC, &sync);

            // Re-queue buffer for continuous capture
            planes[0].m.fd = buffers[buf.index].fd;
            xioctl(v4l2_fd, VIDIOC_QBUF, &buf);
        }
    }

    xioctl(v4l2_fd, VIDIOC_STREAMOFF, &type);

cleanup:
    for (int i = 0; i < BUFFER_COUNT; i++) {
        if (buffers[i].mapped_ptr && buffers[i].mapped_ptr != MAP_FAILED)
            munmap(buffers[i].mapped_ptr, buffers[i].size);
        if (buffers[i].fd > 0)
            close(buffers[i].fd);
    }
    close(heap_fd);
    close(v4l2_fd);
    return 0;
}


