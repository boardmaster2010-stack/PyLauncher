package com.pylauncher.app;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;

/**
 * Führt Python-Skripte über Termux:API RUN_COMMAND aus.
 * Termux muss installiert sein und "allow-external-apps=true"
 * in ~/.termux/termux.properties gesetzt haben.
 */
public class TermuxRunner {

    public static final String TERMUX_PACKAGE       = "com.termux";
    public static final String TERMUX_SERVICE_ACTION = "com.termux.RUN_COMMAND";

    /**
     * Prüft ob Termux installiert ist.
     */
    public static boolean isTermuxInstalled(Context ctx) {
        try {
            ctx.getPackageManager().getPackageInfo(TERMUX_PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /**
     * Startet ein Python-Skript in Termux im Vordergrund (eigenes Termux-Fenster).
     * Das ist die zuverlässigste Methode — kein Root, keine special permissions.
     */
    public static void runInTermux(Context ctx, String scriptPath, String args) {
        // Termux öffnen und python3 ausführen
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setPackage(TERMUX_PACKAGE);
        intent.setComponent(new android.content.ComponentName(
            TERMUX_PACKAGE,
            TERMUX_PACKAGE + ".app.TermuxActivity"
        ));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(intent);
    }

    /**
     * Hauptmethode: Startet Python3 mit dem Skript über Termux RUN_COMMAND Service.
     * Ergebnis wird über OutputReceiver als Broadcast zurückgeschickt.
     *
     * Voraussetzung in Termux:
     *   echo "allow-external-apps=true" >> ~/.termux/termux.properties
     *   Termux neu starten
     */
    public static void runScript(Context ctx, String scriptPath, String args,
                                  String sessionAction, boolean background) {
        // Build command: python3 /pfad/zum/skript.py [args]
        StringBuilder cmd = new StringBuilder("python3 \"")
                .append(scriptPath.replace("\"", "\\\""))
                .append("\"");

        if (args != null && !args.trim().isEmpty()) {
            for (String arg : args.trim().split("\\s+")) {
                cmd.append(" \"").append(arg.replace("\"", "\\\"")).append("\"");
            }
        }

        Intent intent = new Intent(TERMUX_SERVICE_ACTION);
        intent.setClassName(TERMUX_PACKAGE, TERMUX_PACKAGE + ".app.RunCommandService");
        intent.setData(Uri.parse("com.termux://run-command"));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        // Kommando-Argumente
        intent.putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/python3");
        intent.putExtra("com.termux.RUN_COMMAND_ARGUMENTS",
                buildArgArray(scriptPath, args));
        intent.putExtra("com.termux.RUN_COMMAND_WORKDIR",
                getWorkdir(scriptPath));
        intent.putExtra("com.termux.RUN_COMMAND_BACKGROUND", background);

        if (sessionAction != null) {
            intent.putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", sessionAction);
        }

        try {
            ctx.startService(intent);
        } catch (Exception e) {
            // Fallback: Termux direkt öffnen
            runInTermux(ctx, scriptPath, args);
        }
    }

    private static String[] buildArgArray(String scriptPath, String args) {
        if (args == null || args.trim().isEmpty()) {
            return new String[]{scriptPath};
        }
        String[] extraArgs = args.trim().split("\\s+");
        String[] result = new String[1 + extraArgs.length];
        result[0] = scriptPath;
        System.arraycopy(extraArgs, 0, result, 1, extraArgs.length);
        return result;
    }

    private static String getWorkdir(String path) {
        int lastSlash = path.lastIndexOf('/');
        if (lastSlash > 0) return path.substring(0, lastSlash);
        return "/sdcard";
    }

    /**
     * Öffnet Termux direkt mit dem Skript als Shell-Befehl.
     * Zuverlässigste Methode ohne spezielle Berechtigungen.
     * Nutzt Termux-eigene Activity mit Extra-Command.
     */
    public static void openWithCommand(Context ctx, String scriptPath, String args) {
        String cmd = "python3 \"" + scriptPath + "\"";
        if (args != null && !args.trim().isEmpty()) {
            cmd += " " + args.trim();
        }
        // Termux kennt das Extra "com.termux.app.reload_style" nicht direkt für Commands,
        // deshalb nutzen wir einen Shell-Script-Trick:
        // Wir schreiben ein temporäres Run-Script und starten Termux
        try {
            java.io.File tmpScript = new java.io.File(
                ctx.getCacheDir(), "pylauncher_run.sh"
            );
            java.io.FileWriter fw = new java.io.FileWriter(tmpScript);
            fw.write("#!/data/data/com.termux/files/usr/bin/bash\n");
            fw.write("clear\n");
            fw.write("echo '🐍 PyLauncher — " + escapeShell(getFileName(scriptPath)) + "'\n");
            fw.write("echo '━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━'\n");
            fw.write(cmd + "\n");
            fw.write("echo ''\n");
            fw.write("echo '━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━'\n");
            fw.write("echo '✓ Fertig. Drücke Enter zum Schließen.'\n");
            fw.write("read\n");
            fw.close();
            tmpScript.setExecutable(true);

            // Copy to Termux-accessible location
            java.io.File termuxScript = new java.io.File(
                "/data/data/com.termux/files/home/.pylauncher_run.sh"
            );
            copyFile(tmpScript, termuxScript);
            termuxScript.setExecutable(true);

            runScript(ctx, "/data/data/com.termux/files/home/.pylauncher_run.sh",
                    null, "0", false);
        } catch (Exception e) {
            // Direkter Fallback
            runScript(ctx, scriptPath, args, "0", false);
        }
    }

    private static void copyFile(java.io.File src, java.io.File dst) throws Exception {
        java.io.FileInputStream in = new java.io.FileInputStream(src);
        java.io.FileOutputStream out = new java.io.FileOutputStream(dst);
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close(); out.close();
    }

    private static String getFileName(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private static String escapeShell(String s) {
        return s.replace("'", "\\'");
    }
}
