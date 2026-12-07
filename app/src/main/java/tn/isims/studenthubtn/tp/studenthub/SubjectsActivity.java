package tn.isims.studenthubtn.tp.studenthub;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.List;

import tn.isims.studenthubtn.tp.studenthub.adapter.SubjectAdapter;
import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;
import tn.isims.studenthubtn.tp.studenthub.utils.BottomNav;
import tn.isims.studenthubtn.tp.studenthub.utils.SessionManager;

public class SubjectsActivity extends AppCompatActivity {

    private RecyclerView recycler;
    private View layoutEmpty, btnEmptyAdd;
    private TextView tvEmpty, tvEmptyMessage;
    private ImageView ivEmpty;
    private MaterialToolbar toolbar;
    private ExtendedFloatingActionButton fab;
    private SubjectAdapter adapter;
    private SubjectDAO dao;
    private int userId;
    private String query = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subjects);

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recycler = findViewById(R.id.recyclerSubjects);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage);
        ivEmpty = findViewById(R.id.ivEmpty);
        btnEmptyAdd = findViewById(R.id.btnEmptyAdd);
        fab = findViewById(R.id.fabAdd);

        dao = new SubjectDAO(this);
        userId = new SessionManager(this).getUserId();

        adapter = new SubjectAdapter(null, subject -> {
            Intent i = new Intent(this, SubjectDetailsActivity.class);
            i.putExtra("subject_id", subject.getId());
            startActivity(i);
        });
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        fab.setOnClickListener(v -> openAddSubject());
        btnEmptyAdd.setOnClickListener(v -> openAddSubject());

        // Le bouton "Ajouter" se reduit quand on fait defiler la liste vers le bas
        recycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 6) fab.shrink();
                else if (dy < -6) fab.extend();
            }
        });

        setupSearch();

        // Barre de navigation du bas
        BottomNav.setup(this, R.id.nav_subjects);
    }

    private void setupSearch() {
        MenuItem searchItem = toolbar.getMenu().findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        if (searchView == null) return;
        searchView.setQueryHint(getString(R.string.search_subjects));
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String text) {
                searchView.clearFocus();
                return true;
            }
            @Override public boolean onQueryTextChange(String text) {
                query = text == null ? "" : text.trim();
                adapter.filter(query);
                updateEmptyState();
                return true;
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSubjects();
    }

    private void loadSubjects() {
        List<Subject> list = dao.findByUser(userId);
        adapter.setItems(list);

        int count = list.size();
        toolbar.setSubtitle(count == 0 ? null
                : getResources().getQuantityString(R.plurals.subjects_count_plural, count, count));
        updateEmptyState();
    }

    /** Affiche la liste, ou un message clair si elle est vide. */
    private void updateEmptyState() {
        boolean hasResults = adapter.getItemCount() > 0;
        boolean noSubjectsAtAll = adapter.getTotalCount() == 0;

        recycler.setVisibility(hasResults ? View.VISIBLE : View.INVISIBLE);
        layoutEmpty.setVisibility(hasResults ? View.GONE : View.VISIBLE);

        if (noSubjectsAtAll) {
            // Aucune matiere : on invite a ajouter la premiere
            ivEmpty.setImageResource(R.drawable.ic_book);
            tvEmpty.setText(R.string.no_subjects_yet);
            tvEmptyMessage.setText(R.string.empty_subjects_message);
            btnEmptyAdd.setVisibility(View.VISIBLE);
            fab.hide();
        } else {
            // La recherche ne trouve rien
            ivEmpty.setImageResource(R.drawable.ic_search);
            tvEmpty.setText(R.string.no_results_title);
            tvEmptyMessage.setText(getString(R.string.no_results_message, query));
            btnEmptyAdd.setVisibility(View.GONE);
            fab.show();
        }
    }

    private void openAddSubject() {
        startActivity(new Intent(this, AddSubjectActivity.class));
    }
}
