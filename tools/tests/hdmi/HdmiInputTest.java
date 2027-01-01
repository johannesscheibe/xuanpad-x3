package de.lokal.plus;

import android.view.SurfaceHolder;
import com.hisilicon.android.tvapi.HitvManager;
import java.lang.reflect.Proxy;
import java.util.Arrays;

public final class HdmiInputTest {
    private static final HitvManager api = HitvManager.INSTANCE;

    private static void run(int selection, int current, boolean failRelease, String... expected) throws Exception {
        api.calls.clear();
        api.current = 10;
        api.selection = selection;
        api.failRelease = failRelease;
        HdmiInput input = new HdmiInput(message -> {}, true);
        SurfaceHolder holder = (SurfaceHolder) Proxy.newProxyInstance(HdmiInputTest.class.getClassLoader(),
                new Class<?>[]{SurfaceHolder.class}, (proxy, method, args) -> null);
        input.start(holder);
        api.current = current;
        input.reconnect();
        input.close();
        input.reconnect();
        input.close();
        if (!api.calls.equals(Arrays.asList(expected))) throw new AssertionError(api.calls);
    }

    public static void main(String[] args) throws Exception {
        run(0, 10, false, "bind", "select 10 0", "clear", "bind", "deselect 10 false", "clear");
        run(0, 10, true, "bind", "select 10 0", "clear", "bind", "deselect 10 false", "clear");
        run(0, 4, false, "bind", "select 10 0", "clear");
        run(-1, 10, false, "bind", "select 10 0", "clear", "bind", "clear");
    }
}
