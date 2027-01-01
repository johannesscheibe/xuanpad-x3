package de.lokal.plus;

final class SourceStatus {
    static String read() {
        StringBuilder text = new StringBuilder();
        try {
            Class<?> manager = Class.forName("com.hisilicon.android.tvapi.HitvManager");
            Object tv = manager.getMethod("getInstance").invoke(null);
            java.lang.reflect.Method getter = manager.getMethod("getSourceManager");
            Object source = getter.invoke(tv);
            for (String name : new String[]{"getSelectSourceId", "getBootSource", "getSignalStatus",
                    "getVideoDefinition", "getSourceList", "getAvailSourceList"}) {
                text.append("\n").append(name).append(" · ");
                try {
                    Object value = getter.getReturnType().getMethod(name).invoke(source);
                    if (value instanceof Integer) text.append(value);
                    else if (value instanceof java.util.List) {
                        java.util.List<?> list = (java.util.List<?>) value;
                        if (list.stream().allMatch(Integer.class::isInstance)) text.append(list);
                        else text.append("Anzahl ").append(list.size());
                    } else text.append("unbekannt");
                } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                    text.append("nicht lesbar");
                }
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return "Quellen nicht lesbar.";
        }
        return text.toString().trim();
    }
}
