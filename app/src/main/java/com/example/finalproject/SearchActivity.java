package com.example.finalproject;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SearchActivity extends AppCompatActivity {

    private LinearLayout resultContainer;
    private ProgressBar progress;
    private TextView tvEmpty, tvTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        resultContainer = findViewById(R.id.resultContainer);
        progress = findViewById(R.id.progress);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvTitle = findViewById(R.id.tvTitle);
        Button btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        String name = getIntent().getStringExtra("name");
        if (name == null || name.trim().isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }

        tvTitle.setText("Hasil: " + name);
        search(name.trim().toLowerCase());
    }

    private void search(String query) {
        progress.setVisibility(View.VISIBLE);

        // Pencarian awalan: nameLower diawali dengan teks yang diketik
        FirebaseFirestore.getInstance().collection("characters")
                .whereGreaterThanOrEqualTo("nameLower", query)
                .whereLessThanOrEqualTo("nameLower", query + "\uf8ff")
                .get()
                .addOnSuccessListener(snap -> {
                    progress.setVisibility(View.GONE);
                    resultContainer.removeAllViews();

                    if (snap.isEmpty()) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        return;
                    }
                    tvEmpty.setVisibility(View.GONE);

                    LayoutInflater inflater = LayoutInflater.from(this);
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        resultContainer.addView(buildCard(inflater, doc));
                    }
                })
                .addOnFailureListener(e -> {
                    progress.setVisibility(View.GONE);
                    Toast.makeText(this, "Gagal mencari: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    @SuppressWarnings("unchecked")
    private View buildCard(LayoutInflater inflater, DocumentSnapshot doc) {
        View card = inflater.inflate(R.layout.item_search_result, resultContainer, false);

        ImageView ivChar = card.findViewById(R.id.ivChar);
        ImageView ivRelic = card.findViewById(R.id.ivRelic);
        TextView tvName = card.findViewById(R.id.tvName);
        TextView tvTierRole = card.findViewById(R.id.tvTierRole);
        TextView tvTraits = card.findViewById(R.id.tvTraits);
        TextView tvRelicStats = card.findViewById(R.id.tvRelicStats);

        tvName.setText(doc.getString("name"));
        tvTierRole.setText("Tier " + doc.getString("tier") + "  •  " + doc.getString("role"));

        List<String> traits = (List<String>) doc.get("traits");
        tvTraits.setText(traits == null ? "" : "Trait: " + TextUtils.join(", ", traits));

        Glide.with(this)
                .load(doc.getString("imageUrl"))
                .placeholder(android.R.drawable.ic_menu_gallery)
                .centerCrop()
                .into(ivChar);

        Glide.with(this)
                .load(doc.getString("relicImageUrl"))
                .placeholder(android.R.drawable.ic_menu_gallery)
                .centerCrop()
                .into(ivRelic);

        Map<String, Object> stats = (Map<String, Object>) doc.get("relicMainStats");
        if (stats != null) {
            tvRelicStats.setText(
                    "Head: " + stats.get("head") + "\n"
                            + "Hands: " + stats.get("hands") + "\n"
                            + "Body: " + stats.get("body") + "\n"
                            + "Feet: " + stats.get("feet") + "\n"
                            + "Planar Sphere: " + stats.get("planarSphere") + "\n"
                            + "Link Rope: " + stats.get("linkRope"));
        }

        // Tim rekomendasi: slot 1 kiri atas, slot 2 kanan atas, slot 3 di bawah slot 1.
        // Slot hanya tampil kalau anggotanya ada.
        List<String> team = (List<String>) doc.get("team");
        if (team != null && !team.isEmpty()) {
            loadTeam(team, card);
        }

        return card;
    }

    private void loadTeam(List<String> team, View card) {
        int[] slotIds = {R.id.slotTeam1, R.id.slotTeam2, R.id.slotTeam3};
        int[] imageIds = {R.id.ivTeam1, R.id.ivTeam2, R.id.ivTeam3};
        int[] nameIds = {R.id.tvTeam1, R.id.tvTeam2, R.id.tvTeam3};

        FirebaseFirestore.getInstance().collection("characters")
                .whereIn("name", team).get()
                .addOnSuccessListener(snap -> {
                    Map<String, String> images = new HashMap<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        images.put(d.getString("name"), d.getString("imageUrl"));
                    }
                    for (int i = 0; i < team.size() && i < slotIds.length; i++) {
                        String member = team.get(i);
                        card.findViewById(slotIds[i]).setVisibility(View.VISIBLE);
                        ((TextView) card.findViewById(nameIds[i])).setText(member);
                        Glide.with(this)
                                .load(images.get(member))
                                .placeholder(android.R.drawable.ic_menu_gallery)
                                .centerCrop()
                                .into((ImageView) card.findViewById(imageIds[i]));
                    }
                });
    }
}