package cloudxmcapi.bootstrap.fabric.v1.device;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.Executor;

/** 1.21.11 原生确认界面适配；只在协议 774 加载，不依赖 AWT/Swing。 */
final class MinecraftConsentUi {
    private static final Class<?> CLIENT = type("net.minecraft.class_310");
    private static final Class<?> NETWORK = type("net.minecraft.class_634");
    private static final Class<?> TEXT = type("net.minecraft.class_2561");
    private static final Class<?> SCREEN = type("net.minecraft.class_437");
    private static final Method INSTANCE = method(CLIENT, "method_1551");
    private static final Method HANDLER = method(CLIENT, "method_1562");
    private static final Method SET_SCREEN = method(CLIENT, "method_1507", SCREEN);
    private static final Method LITERAL = method(TEXT, "method_30163", String.class);
    private static final Method COMMAND = method(NETWORK, "method_45730", String.class);
    private static final Method CONNECTION = method(NETWORK, "method_48296");
    private static final Method DISCONNECT = method(type("net.minecraft.class_2535"), "method_10747", TEXT);
    private static final Method SERVER = method(NETWORK, "method_45734");
    private static final Field ADDRESS = field(type("net.minecraft.class_642"), "field_3761");
    private static final Field CURRENT_SCREEN = field(CLIENT, "field_1755");
    private static final Field WORLD = field(CLIENT, "field_1687");
    private static final Constructor<?> CONFIRM = constructor(type("net.minecraft.class_410"),
            BooleanConsumer.class, TEXT, TEXT, TEXT, TEXT);

    private MinecraftConsentUi() {}
    static Object client() throws Exception { return INSTANCE.invoke(null); }
    static void execute(Runnable task) throws Exception { ((Executor) client()).execute(task); }
    static Object handler(Object client) throws Exception { return HANDLER.invoke(client); }
    static Object screen(Object client) throws Exception { return CURRENT_SCREEN.get(client); }
    static boolean worldReady(Object client) throws Exception { return WORLD.get(client) != null; }
    static String address(Object handler) throws Exception {
        Object server = SERVER.invoke(handler);
        return server == null ? "" : (String) ADDRESS.get(server);
    }
    static void show(Object client, Object screen) throws Exception { SET_SCREEN.invoke(client, screen); }
    static Object confirm(String title, String body, String agree, String decline, BooleanConsumer answer) throws Exception {
        return CONFIRM.newInstance(answer, literal(title), literal(body), literal(agree), literal(decline));
    }
    static void command(Object handler, String value) throws Exception { COMMAND.invoke(handler, value); }
    static void disconnect(Object handler, String reason) throws Exception {
        DISCONNECT.invoke(CONNECTION.invoke(handler), literal(reason));
    }
    private static Object literal(String value) throws Exception { return LITERAL.invoke(null, value); }
    private static Class<?> type(String name) {
        try { return Class.forName(name); }
        catch (ClassNotFoundException error) { throw new IllegalStateException(name, error); }
    }
    private static Method method(Class<?> owner, String name, Class<?>... args) {
        try { return owner.getMethod(name, args); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException(name, error); }
    }
    private static Field field(Class<?> owner, String name) {
        try { return owner.getField(name); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException(name, error); }
    }
    private static Constructor<?> constructor(Class<?> owner, Class<?>... args) {
        try { return owner.getConstructor(args); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException(owner.getName(), error); }
    }
}
