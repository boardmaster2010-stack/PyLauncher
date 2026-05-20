package com.pylauncher.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextView            tvLogo, tvFileName, tvFilePath;
    private ImageButton         btnClearFile, btnSetup;
    private MaterialButton      btnPickFile, btnRun;
    private TextInputEditText   etArgs;
    private RecyclerView        rvRecent;
    private TextView            tvEmpty;

    private String              selectedPath = null;
    private RecentFilesManager  recentMgr;
    private RecentFilesAdapter  adapter;

    // File picker launcher
    private final ActivityResultLauncher<Intent> filePicker =
        registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) handlePickedUri(uri);
                }
            }
        );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recentMgr = new RecentFilesManager(this);
        bindViews();
        setupLogo();
        setupRecycler();
        setupListeners();
        refreshRecent();

        // Wenn App über Intent geöffnet wurde (z.B. .py Datei angetippt)
        handleIncomingIntent(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshRecent();
    }

    private void bindViews() {
        tvLogo       = findViewById(R.id.tv_logo);
        tvFileName   = findViewById(R.id.tv_file_name);
        tvFilePath   = findViewById(R.id.tv_file_path);
        btnClearFile = findViewById(R.id.btn_clear_file);
        btnPickFile  = findViewById(R.id.btn_pick_file);
        btnRun       = findViewById(R.id.btn_run);
        etArgs       = findViewById(R.id.et_args);
        rvRecent     = findViewById(R.id.rv_recent);
        tvEmpty      = findViewById(R.id.tv_empty);
        btnSetup     = findViewById(R.id.btn_setup);
    }

    private void setupLogo() {
        // "Launcher" in purple, rest white
        SpannableString s = new SpannableString("Launcher");
        s.setSpan(new ForegroundColorSpan(Color.parseColor("#a855f7")),
                0, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvLogo.setText(s);

        // tv_logo_py already has accent color from XML
        TextView tvLogoPy = findViewById(R.id.tv_logo_py);
        tvLogoPy.setText("Py");
    }

    private void setupRecycler() {
        adapter = new RecentFilesAdapter(new RecentFilesAdapter.Listener() {
            @Override
            public void onRun(RecentFilesManager.RecentFile file) {
                selectedPath = file.path;
                updateFileDisplay(file.name, file.path);
                runScript();
            }

            @Override
            public void onSelect(RecentFilesManager.RecentFile file) {
                selectedPath = file.path;
                updateFileDisplay(file.name, file.path);
                btnRun.requestFocus();
            }

            @Override
            public void onRemove(RecentFilesManager.RecentFile file) {
                recentMgr.removeFile(file.path);
                refreshRecent();
            }
        });

        rvRecent.setLayoutManager(new LinearLayoutManager(this));
        rvRecent.setAdapter(adapter);
        rvRecent.setNestedScrollingEnabled(false);
    }

    private void setupListeners() {
        btnPickFile.setOnClickListener(v -> openFilePicker());

        btnRun.setOnClickListener(v -> {
            if (selectedPath == null) {
                Toast.makeText(this, "Bitte zuerst eine .py Datei auswählen", Toast.LENGTH_SHORT).show();
                openFilePicker();
                return;
            }
            runScript();
        });

        btnClearFile.setOnClickListener(v -> clearSelectedFile());

        btnSetup.setOnClickListener(v -> showSetupDialog());
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        // Auf manchen Geräten hilft es, mehrere MIME-Types anzugeben
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
            "text/x-python",
            "text/plain",
            "application/octet-stream",
            "*/*"
        });
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        try {
            filePicker.launch(intent);
        } catch (Exception e) {
            // Fallback: einfacher Intent
            Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
            fallback.setType("*/*");
            filePicker.launch(fallback);
        }
    }

    private void handlePickedUri(Uri uri) {
        // Persistente Zugriffsberechtigung sichern
        try {
            getContentResolver().takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        } catch (Exception ignored) {}

        String name = FileUtils.getFileName(this, uri);

        // Prüfen ob .py
        if (name != null && !FileUtils.isPythonFile(name)) {
            Toast.makeText(this,
                "Warnung: " + name + " ist keine .py Datei",
                Toast.LENGTH_SHORT).show();
        }

        // Echten Pfad ermitteln
        String path = FileUtils.getPath(this, uri);

        if (path == null) {
            // Fallback: in Cache kopieren
            path = FileUtils.copyToCache(this, uri);
        }

        if (path == null) {
            Toast.makeText(this, "Datei konnte nicht gelesen werden", Toast.LENGTH_SHORT).show();
            return;
        }

        selectedPath = path;
        updateFileDisplay(name != null ? name : path, path);
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        Uri data = intent.getData();
        if (data != null) {
            handlePickedUri(data);
        }
    }

    private void updateFileDisplay(String name, String path) {
        tvFileName.setText(name);
        tvFileName.setTextColor(Color.parseColor("#f0f0ff"));
        tvFilePath.setText(path);
        tvFilePath.setVisibility(View.VISIBLE);
        btnClearFile.setVisibility(View.VISIBLE);

        // Run-Button hervorheben
        btnRun.setEnabled(true);
        btnRun.setAlpha(1.0f);
    }

    private void clearSelectedFile() {
        selectedPath = null;
        tvFileName.setText(R.string.no_file);
        tvFileName.setTextColor(Color.parseColor("#9999cc"));
        tvFilePath.setVisibility(View.GONE);
        btnClearFile.setVisibility(View.GONE);
    }

    private void runScript() {
        if (selectedPath == null) return;

        // Termux prüfen
        if (!TermuxRunner.isTermuxInstalled(this)) {
            showTermuxNotFoundDialog();
            return;
        }

        String args = etArgs.getText() != null ? etArgs.getText().toString().trim() : "";

        // Recent speichern
        recentMgr.addFile(selectedPath);
        refreshRecent();

        // Script starten → OutputActivity
        Intent intent = new Intent(this, OutputActivity.class);
        intent.putExtra(OutputActivity.EXTRA_SCRIPT_PATH, selectedPath);
        intent.putExtra(OutputActivity.EXTRA_ARGS, args);
        startActivity(intent);
    }

    private void refreshRecent() {
        List<RecentFilesManager.RecentFile> files = recentMgr.getFiles();
        adapter.setItems(files);
        if (files.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvRecent.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rvRecent.setVisibility(View.VISIBLE);
        }
    }

    private void showTermuxNotFoundDialog() {
        new AlertDialog.Builder(this)
            .setTitle("Termux nicht gefunden")
            .setMessage(getString(R.string.termux_not_found) +
                "\n\nTermux aus F-Droid installieren (nicht aus dem Play Store!):\nhttps://f-droid.org/packages/com.termux/")
            .setPositiveButton("F-Droid öffnen", (d, w) -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://f-droid.org/packages/com.termux/")));
                } catch (Exception ignored) {}
            })
            .setNegativeButton("Abbrechen", null)
            .show();
    }

    private void showSetupDialog() {
        new AlertDialog.Builder(this)
            .setTitle(R.string.termux_setup_title)
            .setMessage(R.string.termux_setup_msg)
            .setPositiveButton(R.string.got_it, null)
            .setNeutralButton("Termux öffnen", (d, w) -> {
                try {
                    Intent i = getPackageManager()
                        .getLaunchIntentForPackage("com.termux");
                    if (i != null) startActivity(i);
                    else Toast.makeText(this, "Termux nicht installiert", Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {}
            })
            .show();
    }
}
