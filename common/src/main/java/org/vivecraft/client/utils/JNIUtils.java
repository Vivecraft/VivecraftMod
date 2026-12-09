package org.vivecraft.client.utils;

import com.kenai.jffi.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class JNIUtils {

    private static final Map<String, FFIInfo> FFIs = new HashMap<>();

    private static FFIInfo get(String format) {
        FFIInfo info = FFIs.get(format);
        if (info == null) {
            String[] parameters = format.split("_");
            Type[] argTypes = new Type[parameters[0].length()];
            if (!parameters[0].isEmpty()) {
                for (int i = 0; i < parameters[0].length(); i++) {
                    argTypes[i] = getType(parameters[0].charAt(i));
                }
            }
            Type returnType = getType(parameters[1].charAt(0));
            CallContext context = CallContext.getCallContext(returnType, argTypes, CallingConvention.DEFAULT, false);

            info = new FFIInfo(context, parameters[0].toCharArray(), argTypes);
            FFIs.put(format, info);
        }
        return info;
    }

    public static float callF(String signature, long __functionAddress, Object... args) {
        FFIInfo info = get(signature);

        HeapInvocationBuffer pointers = getPointers(info.cif, info.args, args);

        return Invoker.getInstance().invokeFloat(info.cif, __functionAddress, pointers);
    }

    public static int callI(String signature, long __functionAddress, Object... args) {
        FFIInfo info = get(signature);

        HeapInvocationBuffer pointers = getPointers(info.cif, info.args, args);

        return Invoker.getInstance().invokeInt(info.cif, __functionAddress, pointers);
    }

    public static boolean callZ(String signature, long __functionAddress, Object... args) {
        FFIInfo info = get(signature);

        HeapInvocationBuffer pointers = getPointers(info.cif, info.args, args);

        return Invoker.getInstance().invokeInt(info.cif, __functionAddress, pointers) == 1;
    }

    public static long callJ(String signature, long __functionAddress, Object... args) {
        FFIInfo info = get(signature);

        HeapInvocationBuffer pointers = getPointers(info.cif, info.args, args);

        return Invoker.getInstance().invokeLong(info.cif, __functionAddress, pointers);
    }

    public static void callV(String signature, long __functionAddress, Object... args) {
        FFIInfo info = get(signature);

        HeapInvocationBuffer pointers = getPointers(info.cif, info.args, args);

        Invoker.getInstance().invokeAddress(info.cif, __functionAddress, pointers);
    }

    private static HeapInvocationBuffer getPointers(CallContext context, char[] types, Object[] args) {
        if (types.length > 0 && args == null || (args != null && types.length != args.length)) {
            throw new IllegalArgumentException(
                "arguments needed but not enough supplied! types:" + Arrays.toString(types) + ", args:" +
                    (args == null ? "null" :
                        Arrays.toString(Arrays.stream(args).map(o -> o.getClass().getSimpleName()).toArray())
                    ));
        }
        HeapInvocationBuffer pointers = new HeapInvocationBuffer(context);
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                switch (types[i]) {
                    case 'I', 'U' -> pointers.putInt((int) args[i]);
                    case 'J' -> pointers.putLong((long) args[i]);
                    case 'F' -> pointers.putFloat((float) args[i]);
                    case 'S' -> pointers.putShort((short) args[i]);
                    case 'Z' -> pointers.putByte((boolean) args[i] ? (byte) 1 : (byte) 0);
                    case 'P' -> pointers.putAddress((long) args[i]);
                }
            }
        }
        return pointers;
    }

    private static Type getType(char c) {
        return switch (c) {
            case 'I' -> Type.SINT32;
            case 'U' -> Type.UINT32;
            case 'J' -> Type.SINT64;
            case 'P' -> Type.POINTER;
            case 'F' -> Type.FLOAT;
            case 'Z' -> Type.UINT8;
            case 'S' -> Type.UINT16;
            case 'V' -> Type.VOID;
            default -> throw new IllegalArgumentException("unknown parameter type: " + c);
        };
    }

    private record FFIInfo(CallContext cif, char[] args, Type[] argTypes) {}
}
