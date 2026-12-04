/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package pe.pi.v4l2reader;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout.PathElement;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.StructLayout;
import java.lang.foreign.SymbolLookup;
import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.VarHandle;
import com.phono.srtplight.Log;

/**
 *
 * @author thp
 */
public class V4l2Ioctls extends V4l2Structs {

    final static long VIDIOC_STREAMOFF = 1074026003L;
    final static long VIDIOC_STREAMON = 1074026002L;
    final static long VIDIOC_QBUF = 3227014671L;
    final static long VIDIOC_REQBUFS = 3222558216L;
    final static long VIDIOC_DQBUF = 3227014673L;
    final static long VIDIOC_S_FMT = 0xC0D05605L;
    final static long VIDIOC_QUERYBUF = 3227014665L;
    final static long VIDIOC_S_PARM = 3234616854L;

    static final long VIDIOC_G_CTRL = 0xC008561B;
    static final long VIDIOC_S_CTRL = 0xC008561C;
    static final int VIDIOC_QUERY_EXT_CTRL = 0xC0E85667;
    static final long UVCIOC_CTRL_QUERY = 0xC0107521L;
    static final int O_RDWR = 2;

    final static int PROT_READ = 0x1, PROT_WRITE = 0x2, MAP_SHARED = 0x01; // strictly mmap not ioctl but hey...
    protected final Arena arena;
    protected final MethodHandle open;
    protected final MethodHandle ioctl;
    protected final MethodHandle strerror;
    protected final SymbolLookup libc;
    protected final MethodHandle close;

    protected final MemorySegment videoCapture;
    // Setup handles
    static final Linker.Option ccs = Linker.Option.captureCallState("errno");
    final StructLayout capturedStateLayout = Linker.Option.captureStateLayout();
    final VarHandle errnoHandle = capturedStateLayout.varHandle(PathElement.groupElement("errno"));
    final MemorySegment capturedErrno;

    static final Linker linker = Linker.nativeLinker();

    public V4l2Ioctls() {
        super();

        arena = Arena.ofAuto();
        libc = linker.defaultLookup(); //

        open = linker.downcallHandle(
                libc.find("open").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT)
        );
        ioctl = linker.downcallHandle(
                libc.find("ioctl").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_LONG, ADDRESS),
                ccs
        );

        close = linker.downcallHandle(
                libc.find("close").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, JAVA_INT)
        );
        // char *strerror(int errnum)
        strerror = linker.downcallHandle(
        libc.find("strerror").orElseThrow(),
            FunctionDescriptor.of(ADDRESS, JAVA_INT)
        );  
        capturedErrno = arena.allocate(capturedStateLayout);
        videoCapture = arena.allocate(JAVA_INT);
        videoCapture.set(JAVA_INT, 0, V4L2_BUF_TYPE_VIDEO_CAPTURE);
    }

    void printErrnoCode(String method) throws Throwable {
        Log.error(method+ " printErrnoCode" );

        // Get more information by consulting the value of errno:
        int errno = (int) errnoHandle.get(capturedErrno, 0);

        // An errno value of 2 (ENOENT) is "No such file or directory"
        Log.error(method+ " errno: " + errno);

        // Convert errno code to a string message:
        String errrorString = ((MemorySegment) strerror.invokeExact(errno))
                .reinterpret(Long.MAX_VALUE).getString(0);
        Log.error(method+ "errno string: " + errrorString);
    }
}
