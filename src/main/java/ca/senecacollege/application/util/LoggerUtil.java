package ca.senecacollege.application.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.*;

public final class LoggerUtil {
    private static final String ROOT_NAME  = "HotelReservationLogger";
    private static final String APP_NAME   = ROOT_NAME + ".app";
    private static final String AUDIT_NAME = ROOT_NAME + ".audit";
    private static final String EXC_NAME   = ROOT_NAME + ".exceptions";
    private static final Logger ROOT  = Logger.getLogger(ROOT_NAME);
    private static final Logger APP   = Logger.getLogger(APP_NAME);
    private static final Logger AUDIT = Logger.getLogger(AUDIT_NAME);
    private static final Logger EXC   = Logger.getLogger(EXC_NAME);
    private static volatile boolean initialized = false;

    private LoggerUtil() {}

    private static void initIfNeeded() {
        if (initialized) return;
        synchronized (LoggerUtil.class) {
            if (initialized) return;
            try {
                Path dir = Paths.get("logs");
                if (!Files.exists(dir)) Files.createDirectories(dir);
                FileHandler systemFH = new FileHandler("logs/system_logs.%g.log", 1024 * 1024, 10, true);
                systemFH.setEncoding("UTF-8");
                systemFH.setLevel(Level.ALL);
                systemFH.setFormatter(new SimpleFormatter());
                ROOT.setUseParentHandlers(false);
                ROOT.setLevel(Level.ALL);
                for (Handler h : ROOT.getHandlers()) ROOT.removeHandler(h);
                ROOT.addHandler(systemFH);
                FileHandler appFH = new FileHandler("logs/hotel_app.%g.log", 1024 * 1024, 10, true);
                appFH.setEncoding("UTF-8");
                appFH.setLevel(Level.ALL);
                appFH.setFormatter(new SimpleFormatter());
                APP.setLevel(Level.ALL);
                APP.setUseParentHandlers(false);
                for (Handler h : APP.getHandlers()) APP.removeHandler(h);
                APP.addHandler(appFH);
                FileHandler auditFH = new FileHandler("logs/admin_activity.%g.log", 1024 * 1024, 10, true);
                auditFH.setEncoding("UTF-8");
                auditFH.setLevel(Level.INFO);
                auditFH.setFormatter(new SimpleFormatter());
                AUDIT.setLevel(Level.INFO);
                AUDIT.setUseParentHandlers(false);
                for (Handler h : AUDIT.getHandlers()) AUDIT.removeHandler(h);
                AUDIT.addHandler(auditFH);
                EXC.setLevel(Level.ALL);
                EXC.setUseParentHandlers(true);
            } catch (IOException e) {
                ConsoleHandler ch = new ConsoleHandler();
                ch.setLevel(Level.ALL);
                ch.setFormatter(new SimpleFormatter());
                ROOT.setUseParentHandlers(false);
                for (Handler h : ROOT.getHandlers()) ROOT.removeHandler(h);
                ROOT.addHandler(ch);
                APP.setUseParentHandlers(true);
                AUDIT.setUseParentHandlers(true);
                EXC.setUseParentHandlers(true);
                ROOT.log(Level.SEVERE, "Failed to initialize file loggers; using console handler.", e);
            }
            initialized = true;
        }
    }

    public static Logger getLogger(Class<?> cls) {
        initIfNeeded();
        return Logger.getLogger(ROOT_NAME + "." + cls.getName());
    }

    public static Logger getLogger(String name) {
        initIfNeeded();
        return Logger.getLogger(ROOT_NAME + "." + name);
    }

    public static Logger getAppLogger(Class<?> cls) {
        initIfNeeded();
        return Logger.getLogger(APP_NAME + "." + cls.getName());
    }

    public static Logger getAuditLogger() {
        initIfNeeded();
        return AUDIT;
    }

    public static void audit(String message) {
        getAuditLogger().info(message);
    }

    public static void logException(String context, Exception e) {
        initIfNeeded();
        Logger.getLogger(EXC_NAME)
                .log(Level.SEVERE, context + ": " + (e == null ? "(null)" : e.getMessage()), e);
    }

    public static void logException(String context, Throwable t) {
        initIfNeeded();
        Logger.getLogger(EXC_NAME)
                .log(Level.SEVERE, context + ": " + (t == null ? "(null)" : t.getMessage()), t);
    }
}
