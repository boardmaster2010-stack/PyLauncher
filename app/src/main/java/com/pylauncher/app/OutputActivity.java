package com.pylauncher.app;

import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

public class OutputActivity extends AppCompatActivity {

    public static final String EXTRA_SCRIPT_PATH = "script_path";
    public static final String EXTRA_ARGS        = "args";

    // Termux sendet Ergebnisse über diesen Broadcast
    private static final String TERMUX_RESULT_ACTION =
        "com.termux.app.RunCommandService.RESULT";

    private TextView       tvFileName, tvStatus, tvOutput;
    private ProgressBar    progressRunning;
    private MaterialButton btnStop, btnRunAgain, btnBackToMain;
    private ImageButton    btnBack, btnCopy, btnClear;
    private ScrollView     scrollOutput;

    private String         scriptPath;
    private String         args;
    private boolean        isRunning = false;

    private final SpannableStringBuilder outputBuffer = new SpannableStringBuilder();
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    // Empfängt Ergebnis von Termux RUN_COMMAND
    private final BroadcastReceiver termuxResultReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context ctx, Intent intent) {
            int exitCode = intent.getIntExtra("exit_code", -1);
            String stdout = intent.getStringExtra("stdout");
            String stderr = intent.getStringExtra("stderr");
            String errmsg = intent.getStringExtra("errmsg");

            uiHandler.post(() -> {
                if (stdout != null && !stdout.isEmpty()) {
                    appendOutput(stdout, Color.parseColor("#c0ffc0"));
                }
                if (stderr != null && !stderr.isEmpty()) {
                    appendOutput(stderr, Color.parseColor("#ff6060"));
                }
                if (errmsg != null && !errmsg.isEmpty()) {
                    appendOutput("⚙ " + errmsg, Color.parseColor("#a855f7"));
                }
                setFinished(exitCode);
            });
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_output);

        scriptPath = getIntent().getStringExtra(EXTRA_SCRIPT_PATH);
        args       = getIntent().getStringExtra(EXTRA_ARGS);

        bindViews();
        setupListeners();
        showScriptInfo();

        // Broadcast-Receiver registrieren
        IntentFilter filter = new IntentFilter(TERMUX_RESULT_ACTION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(termuxResultReceiver, filter, RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(termuxResultReceiver, filter);
        }

        // Script sofort starten
        runScript();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(termuxResultReceiver); } catch (Exception ignored) {}
    }

    private void bindViews() {
        tvFileName      = findViewById(R.id.tv_out_filename);
        tvStatus        = findViewById(R.id.tv_out_status);
        tvOutput        = findViewById(R.id.tv_output);
        progressRunning = findViewById(R.id.progress_running);
        btnStop         = findViewById(R.id.btn_stop);
        btnRunAgain     = findViewById(R.id.btn_run_again);
        btnBackToMain   = findViewById(R.id.btn_back_to_main);
        btnBack         = findViewById(R.id.btn_back);
        btnCopy         = findViewById(R.id.btn_copy);
        btnClear        = findViewById(R.id.btn_clear);
        scrollOutput    = findViewById(R.id.scroll_output);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnBackToMain.setOnClickListener(v -> finish());

        btnRunAgain.setOnClickListener(v -> {
            clearOutput();
            runScript();
        });

        btnStop.setOnClickListener(v -> {
            // Termux-Prozess kann nicht direkt gestoppt werden ohne Root.
            // Wir zeigen einen Hinweis und markieren als gestoppt.
            appendOutput("\n⏹ Manuell gestoppt (Termux-Fenster schließen zum Abbrechen)",
                Color.parseColor("#f59e0b"));
            setFinished(130); // 130 = SIGINT
        });

        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("Output", outputBuffer.toString()));
            Toast.makeText(this, "Ausgabe kopiert", Toast.LENGTH_SHORT).show();
        });

        btnClear.setOnClickListener(v -> clearOutput());
    }

    private void showScriptInfo() {
        String name = scriptPath != null
            ? scriptPath.substring(scriptPath.lastIndexOf('/') + 1)
            : "unbekannt";
        tvFileName.setText(name);
        setStatus("Bereit", Color.parseColor("#9999cc"));
    }

    private void runScript() {
        if (scriptPath == null) {
            appendOutput("Fehler: Kein Skriptpfad angegeben", Color.parseColor("#ff6060"));
            return;
        }

        isRunning = true;
        setStatus("⚙ Wird ausgeführt…", Color.parseColor("#00ffaa"));
        progressRunning.setVisibility(View.VISIBLE);
        btnStop.setVisibility(View.VISIBLE);
        btnRunAgain.setEnabled(false);
        btnRunAgain.setAlpha(0.5f);

        // Startzeile
        String name = scriptPath.substring(scriptPath.lastIndexOf('/') + 1);
        appendOutput("▶ " + name
            + (args != null && !args.isEmpty() ? " " + args : "")
            + "\n", Color.parseColor("#00ffaa"));
        appendOutput("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n",
            Color.parseColor("#1e1e3a"));

        // Termux starten
        // Methode 1: Hintergrund-Service (gibt Broadcast zurück)
        // Methode 2: Termux-Vordergrund (sicherer, immer funktionsfähig)
        launchViaTermux();
    }

    /**
     * Startet Termux im Vordergrund mit dem Skript.
     * Das ist die zuverlässigste Methode ohne root/special permissions.
     * Termux öffnet sich, führt das Skript aus, der User sieht den Output direkt.
     */
    private void launchViaTermux() {
        try {
            // Versuche RUN_COMMAND Service (Hintergrund)
            TermuxRunner.runScript(this, scriptPath, args, "0", false);

            // Da wir keinen zuverlässigen Callback haben ohne Termux:API,
            // zeigen wir einen Hinweis und simulieren Fertigstellung nach kurzer Zeit
            appendOutput("\n🐍 Skript wurde an Termux übergeben.\n",
                Color.parseColor("#9999cc"));
            appendOutput("   Termux öffnet sich automatisch mit der Ausgabe.\n",
                Color.parseColor("#9999cc"));
            appendOutput("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n",
                Color.parseColor("#1e1e3a"));

            // Nach 2 Sekunden als "übergeben" markieren
            uiHandler.postDelayed(() -> {
                if (isRunning) {
                    setStatus("✓ An Termux übergeben", Color.parseColor("#22c55e"));
                    progressRunning.setVisibility(View.GONE);
                    btnStop.setVisibility(View.GONE);
                    btnRunAgain.setEnabled(true);
                    btnRunAgain.setAlpha(1.0f);
                    isRunning = false;
                }
            }, 2000);

        } catch (Exception e) {
            appendOutput("Fehler: " + e.getMessage(), Color.parseColor("#ff6060"));
            setFinished(1);
        }
    }

    private void setFinished(int exitCode) {
        isRunning = false;
        progressRunning.setVisibility(View.GONE);
        btnStop.setVisibility(View.GONE);
        btnRunAgain.setEnabled(true);
        btnRunAgain.setAlpha(1.0f);

        if (exitCode == 0) {
            appendOutput("\n✓ Erfolgreich beendet (Exit 0)\n",
                Color.parseColor("#22c55e"));
            setStatus("✓ Fertig", Color.parseColor("#22c55e"));
        } else {
            appendOutput("\n✗ Beendet mit Code " + exitCode + "\n",
                Color.parseColor("#ef4444"));
            setStatus("✗ Fehler (Exit " + exitCode + ")", Color.parseColor("#ef4444"));
        }

        scrollToBottom();
    }

    private void setStatus(String text, int color) {
        tvStatus.setText(text);
        tvStatus.setTextColor(color);
    }

    private void appendOutput(String text, int color) {
        int start = outputBuffer.length();
        outputBuffer.append(text);
        outputBuffer.setSpan(
            new ForegroundColorSpan(color),
            start, outputBuffer.length(),
            SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        tvOutput.setText(outputBuffer);
        scrollToBottom();
    }

    private void clearOutput() {
        outputBuffer.clear();
        outputBuffer.clearSpans();
        tvOutput.setText("");
    }

    private void scrollToBottom() {
        scrollOutput.post(() ->
            scrollOutput.fullScroll(ScrollView.FOCUS_DOWN)
        );
    }
}
