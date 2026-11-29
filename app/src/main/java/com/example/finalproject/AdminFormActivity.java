package com.example.finalproject;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public class AdminFormActivity extends AppCompatActivity {

    private static final String[] TIERS = {"A", "B", "C", "D", "E"};

    private TextInputEditText etImageUrl, etName, etRelicUrl;
    private RadioGroup rgRole;
    private SeekBar sbTier;
    private TextView tvTier, tvFormTitle;
    private Spinner spTrait1, spTrait2, spTrait3;
    private Spinner spTeam1, spTeam2, spTeam3;
    private Spinner spBody, spFeet, spPlanar, spLinkRope;
    private Button btnSave, btnBack;
    private ProgressBar progress;

    // null = mode tambah, terisi = mode edit
    private String docId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Hanya admin (sudah login) yang boleh membuka form ini
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Login admin dulu", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_admin_form);

        docId = getIntent().getStringExtra("docId");

        tvFormTitle = findViewById(R.id.tvFormTitle);
        etImageUrl = findViewById(R.id.etImageUrl);
        etName = findViewById(R.id.etName);
        etRelicUrl = findViewById(R.id.etRelicUrl);
        rgRole = findViewById(R.id.rgRole);
        sbTier = findViewById(R.id.sbTier);
        tvTier = findViewById(R.id.tvTier);
        spTrait1 = findViewById(R.id.spTrait1);
        spTrait2 = findViewById(R.id.spTrait2);
        spTrait3 = findViewById(R.id.spTrait3);
        spTeam1 = findViewById(R.id.spTeam1);
        spTeam2 = findViewById(R.id.spTeam2);
        spTeam3 = findViewById(R.id.spTeam3);
        spBody = findViewById(R.id.spBody);
        spFeet = findViewById(R.id.spFeet);
        spPlanar = findViewById(R.id.spPlanar);
        spLinkRope = findViewById(R.id.spLinkRope);
        btnSave = findViewById(     R.id.btnSave);
        btnBack = findViewById(R.id.btnBack);
        progress = findViewById(R.id.progress);

        setupSpinner(spTrait1, R.array.traits);
        setupSpinner(spTrait2, R.array.traits);
        setupSpinner(spTrait3, R.array.traits);
        setupSpinner(spBody, R.array.relic_body);
        setupSpinner(spFeet, R.array.relic_feet);
        setupSpinner(spPlanar, R.array.relic_planar_sphere);
        setupSpinner(spLinkRope, R.array.relic_link_rope);

        // Trait dan tim dinamis: spinner berikutnya muncul setelah yang sebelumnya diisi (maks 3)
        chain(spTrait1, spTrait2);
        chain(spTrait2, spTrait3);
        chain(spTeam1, spTeam2);
        chain(spTeam2, spTeam3);

        sbTier.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int value, boolean fromUser) {
                tvTier.setText("Tier: " + TIERS[value]);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnBack.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveCharacter());

        if (docId == null) {
            loadTeamOptions(null);
        } else {
            tvFormTitle.setText("Edit Karakter");
            btnSave.setText("Perbarui");
            etName.setEnabled(false); // nama jadi acuan tim dan pencarian
            loadForEdit();
        }
    }

    private void setupSpinner(Spinner spinner, int arrayRes) {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, arrayRes, R.layout.spinner_item);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void chain(Spinner current, Spinner next) {
        current.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (pos == 0) {
                    next.setSelection(0);
                    next.setVisibility(View.GONE);
                } else {
                    next.setVisibility(View.VISIBLE);
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    // Pilihan tim diambil dari database; preselect dipakai saat mode edit
    private void loadTeamOptions(List<String> preselect) {
        FirebaseFirestore.getInstance().collection("characters").orderBy("name").get()
                .addOnSuccessListener(snap -> {
                    List<String> names = new ArrayList<>();
                    names.add("Pilih karakter");
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        if (d.getId().equals(docId)) continue; // tidak bisa memilih diri sendiri
                        names.add(d.getString("name"));
                    }
                    setupTeamSpinner(spTeam1, names);
                    setupTeamSpinner(spTeam2, names);
                    setupTeamSpinner(spTeam3, names);
                    fillSpinners(preselect, spTeam1, spTeam2, spTeam3);
                });
    }

    private void setupTeamSpinner(Spinner sp, List<String> names) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, names);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        sp.setAdapter(adapter);
    }

    // ---------- Mode edit ----------

    private void loadForEdit() {
        progress.setVisibility(View.VISIBLE);
        FirebaseFirestore.getInstance().collection("characters").document(docId).get()
                .addOnSuccessListener(doc -> {
                    progress.setVisibility(View.GONE);
                    if (!doc.exists()) {
                        Toast.makeText(this, "Data tidak ditemukan", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    fillForm(doc);
                })
                .addOnFailureListener(e -> {
                    progress.setVisibility(View.GONE);
                    Toast.makeText(this, "Gagal memuat data: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                    finish();
                });
    }

    @SuppressWarnings("unchecked")
    private void fillForm(DocumentSnapshot doc) {
        etName.setText(doc.getString("name"));
        etImageUrl.setText(doc.getString("imageUrl"));
        etRelicUrl.setText(doc.getString("relicImageUrl"));

        String role = doc.getString("role");
        if ("DPS".equals(role)) {
            rgRole.check(R.id.rbDps);
        } else if ("Amplifier".equals(role)) {
            rgRole.check(R.id.rbAmplifier);
        } else if ("Sustain".equals(role)) {
            rgRole.check(R.id.rbSustain);
        }

        String tier = doc.getString("tier");
        for (int i = 0; i < TIERS.length; i++) {
            if (TIERS[i].equals(tier)) sbTier.setProgress(i);
        }

        fillSpinners((List<String>) doc.get("traits"), spTrait1, spTrait2, spTrait3);

        Map<String, Object> stats = (Map<String, Object>) doc.get("relicMainStats");
        if (stats != null) {
            setSpinnerValue(spBody, stats.get("body"));
            setSpinnerValue(spFeet, stats.get("feet"));
            setSpinnerValue(spPlanar, stats.get("planarSphere"));
            setSpinnerValue(spLinkRope, stats.get("linkRope"));
        }

        // Pilihan tim dimuat dulu, lalu nilai lama dipilihkan
        loadTeamOptions((List<String>) doc.get("team"));
    }

    private void fillSpinners(List<String> values, Spinner... spinners) {
        if (values == null) return;
        for (int i = 0; i < spinners.length && i < values.size(); i++) {
            spinners[i].setVisibility(View.VISIBLE);
            setSpinnerValue(spinners[i], values.get(i));
        }
    }

    private void setSpinnerValue(Spinner spinner, Object value) {
        if (value == null || spinner.getAdapter() == null) return;
        String target = String.valueOf(value);
        for (int i = 0; i < spinner.getAdapter().getCount(); i++) {
            if (target.equals(String.valueOf(spinner.getAdapter().getItem(i)))) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    // ---------- Simpan (tambah atau perbarui) ----------

    private void saveCharacter() {
        String name = etName.getText().toString().trim();
        String imageUrl = etImageUrl.getText().toString().trim();
        String relicUrl = etRelicUrl.getText().toString().trim();

        if (imageUrl.isEmpty()) {
            etImageUrl.setError("URL gambar wajib diisi");
            return;
        }
        if (name.isEmpty()) {
            etName.setError("Nama wajib diisi");
            return;
        }

        String role;
        int checkedId = rgRole.getCheckedRadioButtonId();
        if (checkedId == R.id.rbDps) {
            role = "DPS";
        } else if (checkedId == R.id.rbAmplifier) {
            role = "Amplifier";
        } else if (checkedId == R.id.rbSustain) {
            role = "Sustain";
        } else {
            Toast.makeText(this, "Pilih role dulu", Toast.LENGTH_SHORT).show();
            return;
        }

        if (spTrait1.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Pilih minimal satu trait", Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> traits = new ArrayList<>();
        addSelected(traits, spTrait1);
        addSelected(traits, spTrait2);
        addSelected(traits, spTrait3);

        if (traits.size() != new HashSet<>(traits).size()) {
            Toast.makeText(this, "Trait tidak boleh sama", Toast.LENGTH_SHORT).show();
            return;
        }

        // Tim rekomendasi (opsional)
        List<String> team = new ArrayList<>();
        addSelected(team, spTeam1);
        addSelected(team, spTeam2);
        addSelected(team, spTeam3);

        if (team.size() != new HashSet<>(team).size()) {
            Toast.makeText(this, "Anggota tim tidak boleh sama", Toast.LENGTH_SHORT).show();
            return;
        }
        if (team.contains(name)) {
            Toast.makeText(this, "Karakter tidak boleh jadi anggota timnya sendiri",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> relicStats = new HashMap<>();
        relicStats.put("head", "HP");
        relicStats.put("hands", "ATK");
        relicStats.put("body", spBody.getSelectedItem().toString());
        relicStats.put("feet", spFeet.getSelectedItem().toString());
        relicStats.put("planarSphere", spPlanar.getSelectedItem().toString());
        relicStats.put("linkRope", spLinkRope.getSelectedItem().toString());

        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("nameLower", name.toLowerCase());
        data.put("tier", TIERS[sbTier.getProgress()]);
        data.put("role", role);
        data.put("imageUrl", imageUrl);
        data.put("traits", traits);
        data.put("team", team);
        data.put("relicImageUrl", relicUrl);
        data.put("relicMainStats", relicStats);

        progress.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        com.google.android.gms.tasks.Task<?> task;
        if (docId == null) {
            task = db.collection("characters").add(data);
        } else {
            task = db.collection("characters").document(docId).set(data);
        }

        task.addOnSuccessListener(result -> {
            Toast.makeText(this,
                    docId == null ? "Karakter tersimpan" : "Karakter diperbarui",
                    Toast.LENGTH_SHORT).show();
            finish();
        }).addOnFailureListener(e -> {
            progress.setVisibility(View.GONE);
            btnSave.setEnabled(true);
            Toast.makeText(this, "Gagal menyimpan: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        });
    }

    // Ambil pilihan dari Spinner yang tampil dan bukan placeholder
    private void addSelected(List<String> list, Spinner spinner) {
        if (spinner.getVisibility() == View.VISIBLE && spinner.getSelectedItemPosition() > 0) {
            list.add(spinner.getSelectedItem().toString());
        }
    }
}