package dev.nova.visuals.util;

import org.lwjgl.glfw.GLFW;

/** Прямой опрос GLFW. Окно берём из текущего GL-контекста (клиентский поток = поток рендера). */
public final class Input {
    private Input() {}
    public static long handle() { return GLFW.glfwGetCurrentContext(); }
    public static boolean key(int k) { return GLFW.glfwGetKey(handle(), k) == GLFW.GLFW_PRESS; }
    public static boolean mouse(int b) { return GLFW.glfwGetMouseButton(handle(), b) == GLFW.GLFW_PRESS; }
}
