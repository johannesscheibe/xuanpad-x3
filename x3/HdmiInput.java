package de.lokal.plus;

import android.view.Surface;
import android.view.SurfaceHolder;
import java.util.List;
import java.lang.reflect.Method;
import java.util.function.Consumer;

final class HdmiInput {
    private final Consumer<String> log;
    private final Class<?> api;
    private final Object source;
    private final Class<?> displayType;
    private Object display;
    private boolean selected;
    private Object selectionCode;

    HdmiInput(Consumer<String> log, boolean useHolder) throws ReflectiveOperationException {
        this.log = log;
        displayType = useHolder ? SurfaceHolder.class : Surface.class;
        Class<?> manager = Class.forName("com.hisilicon.android.tvapi.HitvManager");
        Method getter = manager.getMethod("getSourceManager");
        api = getter.getReturnType();
        source = getter.invoke(manager.getMethod("getInstance").invoke(null));
    }

    void start(SurfaceHolder holder) throws ReflectiveOperationException {
        Object available = api.getMethod("getAvailSourceList").invoke(source);
        if (!(available instanceof List) || !((List<?>) available).contains(10))
            throw new IllegalStateException("Quelle 10 fehlt. HDMI-Signal prüfen.");
        if (!Integer.valueOf(10).equals(api.getMethod("getSelectSourceId").invoke(source)))
            throw new IllegalStateException("Andere Quelle aktiv. Erst Quellenwahl öffnen.");
        api.getMethod("clearVideoDisplay", displayType);
        Method bind = api.getMethod("setVideoDisplay", displayType);
        Object target = displayType == Surface.class ? holder.getSurface() : holder;
        Object bound = bind.invoke(source, target);
        log.accept("Anzeige " + displayType.getSimpleName() + " · " + bound);
        if (!Integer.valueOf(0).equals(bound)) throw new IllegalStateException("Anzeige nicht verfügbar.");
        display = target;
        // ProjectionUtil.selectSourceHdmi in com.smart.setting uses input 10 and window 0.
        Object result = api.getMethod("selectSource", int.class, int.class).invoke(source, 10, 0);
        selectionCode = result;
        selected = Integer.valueOf(0).equals(result);
        log.accept("selectSource(10, 0) · " + result);
        if (!selected
                && !Integer.valueOf(0).equals(api.getMethod("getSignalStatus").invoke(source)))
            throw new IllegalStateException("HDMI-Signal nicht bestätigt.");
    }

    String reconnect() throws ReflectiveOperationException {
        if (display == null || !Integer.valueOf(10).equals(api.getMethod("getSelectSourceId").invoke(source)))
            return "HDMI nicht aktiv";
        Object signal = api.getMethod("getSignalStatus").invoke(source);
        Object cleared = api.getMethod("clearVideoDisplay", displayType).invoke(source, display);
        Object bound = api.getMethod("setVideoDisplay", displayType).invoke(source, display);
        log.accept("Start " + selectionCode + " · Signal " + signal + " · Lösen " + cleared + " · Binden " + bound);
        return Integer.valueOf(0).equals(bound) ? "HDMI-Anzeige neu verbunden" : "HDMI-Verbindung fehlgeschlagen";
    }

    String close() {
        if (display == null) return null;
        String status = "HDMI-Auswahl unbestätigt · keine Abwahl";
        Object target = display;
        display = null;
        if (selected) {
            selected = false;
            try {
                Object current = api.getMethod("getSelectSourceId").invoke(source);
                if (Integer.valueOf(10).equals(current)) {
                    Object result = api.getMethod("deselectSource", int.class, boolean.class)
                            .invoke(source, 10, false);
                    status = "Start " + selectionCode + " · Abwahl " + result;
                } else {
                    status = "Keine Abwahl · Quelle " + current;
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                status = "HDMI-Abwahl fehlgeschlagen · " + e.getClass().getSimpleName();
            }
        }
        try {
            Object result = api.getMethod("clearVideoDisplay", displayType).invoke(source, target);
            status += " · Anzeige " + result;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            status += " · Anzeigefehler " + e.getClass().getSimpleName();
        }
        log.accept(status);
        return status;
    }
}
