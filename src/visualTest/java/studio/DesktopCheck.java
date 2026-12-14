package studio;

import java.lang.foreign.*;
import java.util.Arrays;
import static java.lang.foreign.ValueLayout.*;

/** Refuse to create GPU resources unless started on the named, inactive QA desktop. */
public final class DesktopCheck {
    public static void main(String[] args) throws Throwable {
        try (var arena = Arena.ofConfined()) {
            var linker = Linker.nativeLinker();
            var user = SymbolLookup.libraryLookup("user32", arena);
            var kernel = SymbolLookup.libraryLookup("kernel32", arena);
            int id = (int)linker.downcallHandle(kernel.find("GetCurrentThreadId").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT)).invokeExact();
            var desk = (MemorySegment)linker.downcallHandle(user.find("GetThreadDesktop").orElseThrow(),
                FunctionDescriptor.of(ADDRESS, JAVA_INT)).invokeExact(id);
            var buf = arena.allocate(512);
            int ok = (int)linker.downcallHandle(user.find("GetUserObjectInformationA").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, ADDRESS, JAVA_INT, ADDRESS))
                .invokeExact(desk, 2, buf, 512, MemorySegment.NULL);
            String name = buf.getString(0);
            if (ok == 0 || !name.startsWith("PetalQA_") || !name.equals(System.getenv("PETAL_QA_DESKTOP"))
                    || !"null".equals(System.getenv("ALSOFT_DRIVERS"))) throw new IllegalStateException("Private desktop required");
            System.out.println("Confirmed private desktop and null audio.");
        }
        Class.forName(args[0]).getMethod("main",String[].class)
            .invoke(null,(Object) Arrays.copyOfRange(args,1,args.length));
    }
}
