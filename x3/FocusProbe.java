package de.lokal.plus;

final class FocusProbe {
    private final Class<?> api;
    private final Object motor;

    static FocusProbe connect() throws ReflectiveOperationException {
        Class<?> manager = Class.forName("com.hisilicon.android.tvapi.HitvManager");
        Object tv = manager.getMethod("getInstance").invoke(null);
        java.lang.reflect.Method getter = manager.getMethod("getCusEx");
        return new FocusProbe(getter.getReturnType(), getter.invoke(tv));
    }

    FocusProbe(Class<?> api, Object motor) {
        this.api = api;
        this.motor = motor;
    }

    int move(boolean up, int command) throws ReflectiveOperationException {
        return (Integer) api.getMethod("manualFocus", boolean.class, int.class).invoke(motor, up, command);
    }
}
