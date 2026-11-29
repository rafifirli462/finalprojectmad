package com.example.finalproject;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String[] TIERS = {"A", "B", "C", "D", "E"};
    private static final int[] TIER_COLORS = {
            Color.parseColor("#D4A017"),
            Color.parseColor("#7B52C9"),
            Color.parseColor("#2E86C1"),
            Color.parseColor("#27AE60"),
            Color.parseColor("#7F8C8D")
    };

    private TextInputEditText etSearch;
    private Button btnAdminLogin, btnAddCharacter, btnLogout;
    private LinearLayout adminBar, tierContainer;
    private ProgressBar progress;
    private TextView tvEmpty;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        etSearch = findViewById(R.id.etSearch);
        btnAdminLogin = findViewById(R.id.btnAdminLogin);
        btnAddCharacter = findViewById(R.id.btnAddCharacter);
        btnLogout = findViewById(R.id.btnLogout);
        adminBar = findViewById(R.id.adminBar);
        tierContainer = findViewById(R.id.tierContainer);
        progress = findViewById(R.id.progress);
        tvEmpty = findViewById(R.id.tvEmpty);

        btnAdminLogin.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AdminLoginActivity.class)));

        btnAddCharacter.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AdminFormActivity.class)));

        btnLogout.setOnClickListener(v -> {
            auth.signOut();
            updateAdminUi();
            Toast.makeText(this, "Logout berhasil", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btnCalc).setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, DamageCalcActivity.class)));
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                doSearch();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        updateAdminUi();
        loadCharacters();
    }

    private void updateAdminUi() {
        boolean loggedIn = auth.getCurrentUser() != null;
        btnAdminLogin.setVisibility(loggedIn ? View.GONE : View.VISIBLE);
        adminBar.setVisibility(loggedIn ? View.VISIBLE : View.GONE);
    }

    private void doSearch() {
        String name = etSearch.getText().toString().trim();
        if (name.isEmpty()) {
            etSearch.setError("Isi nama karakter");
            return;
        }
        Intent intent = new Intent(MainActivity.this, SearchActivity.class);
        intent.putExtra("name", name);
        startActivity(intent);
    }

    private void loadCharacters() {
        progress.setVisibility(View.VISIBLE);
        db.collection("characters").orderBy("name").get()
                .addOnSuccessListener(snap -> {
                    progress.setVisibility(View.GONE);
                    buildTable(snap);
                })
                .addOnFailureListener(e -> {
                    progress.setVisibility(View.GONE);
                    Toast.makeText(this, "Gagal memuat data: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    @SuppressWarnings("unchecked")
    private void buildTable(QuerySnapshot snap) {
        tierContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        // Siapkan 5 baris tier, tiap baris punya 3 kolom (DPS, Amplifier, Sustain)
        LinearLayout[][] cols = new LinearLayout[TIERS.length][3];
        for (int i = 0; i < TIERS.length; i++) {
            View row = inflater.inflate(R.layout.item_tier_row, tierContainer, false);
            TextView label = row.findViewById(R.id.tvTierLabel);
            label.setText(TIERS[i]);
            label.setBackgroundColor(TIER_COLORS[i]);
            cols[i][0] = row.findViewById(R.id.colDps);
            cols[i][1] = row.findViewById(R.id.colAmp);
            cols[i][2] = row.findViewById(R.id.colSustain);
            tierContainer.addView(row);
        }

        // Taruh tiap karakter di baris dan kolom yang sesuai
        for (DocumentSnapshot doc : snap.getDocuments()) {
            final String docId = doc.getId();
            final String name = doc.getString("name");
            String tier = doc.getString("tier");
            String role = doc.getString("role");
            String imageUrl = doc.getString("imageUrl");
            List<String> traits = (List<String>) doc.get("traits");

            int t = tierIndex(tier);
            int r = roleIndex(role);
            if (t < 0 || r < 0) continue;

            View card = inflater.inflate(R.layout.item_character, cols[t][r], false);
            ImageView iv = card.findViewById(R.id.ivChar);
            TextView tvName = card.findViewById(R.id.tvName);
            TextView tvTraits = card.findViewById(R.id.tvTraits);

            tvName.setText(name);
            tvTraits.setText(traits == null ? "" : TextUtils.join(", ", traits));

            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .centerCrop()
                    .into(iv);

            // Ketuk: lihat detail
            card.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, SearchActivity.class);
                intent.putExtra("name", name);
                startActivity(intent);
            });

            // Tekan lama: menu edit/hapus, khusus admin yang sedang login
            card.setOnLongClickListener(v -> {
                if (auth.getCurrentUser() != null) {
                    showAdminMenu(docId, name);
                }
                return true;
            });

            cols[t][r].addView(card);
        }

        tvEmpty.setVisibility(snap.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showAdminMenu(String docId, String name) {
        new AlertDialog.Builder(this)
                .setTitle(name)
                .setItems(new String[]{"Edit", "Hapus"}, (dialog, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(MainActivity.this, AdminFormActivity.class);
                        intent.putExtra("docId", docId);
                        startActivity(intent);
                    } else {
                        confirmDelete(docId, name);
                    }
                })
                .show();
    }

    private void confirmDelete(String docId, String name) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus karakter")
                .setMessage("Yakin ingin menghapus " + name + "?")
                .setPositiveButton("Hapus", (dialog, which) -> deleteCharacter(docId, name))
                .setNegativeButton("Batal", null)
                .show();
    }

    private void deleteCharacter(String docId, String name) {
        db.collection("characters").document(docId).delete()
                .addOnSuccessListener(unused -> {
                    // Cabut nama karakter ini dari tim karakter lain
                    db.collection("characters").whereArrayContains("team", name).get()
                            .addOnSuccessListener(snap -> {
                                for (DocumentSnapshot d : snap.getDocuments()) {
                                    d.getReference().update("team", FieldValue.arrayRemove(name));
                                }
                            });
                    Toast.makeText(this, "Karakter dihapus", Toast.LENGTH_SHORT).show();
                    loadCharacters();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Gagal menghapus: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    private int tierIndex(String tier) {
        for (int i = 0; i < TIERS.length; i++) {
            if (TIERS[i].equals(tier)) return i;
        }
        return -1;
    }

    private int roleIndex(String role) {
        if ("DPS".equals(role)) return 0;
        if ("Amplifier".equals(role)) return 1;
        if ("Sustain".equals(role)) return 2;
        return -1;
    }
}