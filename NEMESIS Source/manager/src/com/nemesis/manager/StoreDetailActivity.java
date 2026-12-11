package com.nemesis.manager;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import java.io.File;

/** One Store package: its details, Install or Update, and Uninstall. Resolved again on
 *  every resume, so the buttons are right after an install or uninstall popup. */
public class StoreDetailActivity extends Activity {
    private String root;
    private String path;
    private StoreList.Entry entry;
    private int gen;
    private boolean failed;
    /** Its install or removal while one runs or waits (poll), else null. */
    private StoreActivity.Work work;
    private String workSig;
    private final Handler handler = new Handler();
    private boolean polling;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.ensureWatchdog();
        if (!Ui.setLayout(this, R.layout.activity_package)) {
            Ui.close(this);
            return;
        }
        Ui.bindTitle(this, R.string.store);
        ((TextView) findViewById(R.id.title_bar_text)).setText(getIntent().getStringExtra("store_name"));
        root = getIntent().getStringExtra("store_root");
        path = getIntent().getStringExtra("store_path");
        findViewById(R.id.btn_a).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                onInstall();
            }
        });
        findViewById(R.id.btn_b).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                onUninstall();
            }
        });
        show(fresh(), true, false);
    }

    private StoreList.Entry fresh() {
        StoreList.Entry e = new StoreList.Entry();
        Intent i = getIntent();
        e.id = i.getStringExtra("store_id");
        e.name = i.getStringExtra("store_name");
        e.shortDesc = i.getStringExtra("store_short");
        e.published = i.getStringExtra("store_published");
        String cl = i.getStringExtra("store_changelog");
        e.changelog = cl == null ? "" : cl;
        // The list's version until the descriptor answers, so "What's new" names it at once.
        String v = i.getStringExtra("store_version");
        e.version = v == null ? "" : v;
        e.path = path;
        return e;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (findViewById(R.id.log_text) == null) return;
        reload();
        polling = true;
        handler.removeCallbacks(poll);
        handler.post(poll);
    }

    @Override
    protected void onPause() {
        polling = false;
        // Read afresh on return: a job that ended meanwhile must not flash its old progress.
        work = null;
        workSig = null;
        handler.removeCallbacks(poll);
        super.onPause();
    }

    /** Follows the queue as the Store's list does; when the work ends the page is read again. */
    private final Runnable poll = new Runnable() {
        public void run() {
            if (!polling || isFinishing()) return;
            String id = entry != null ? entry.id : null;
            StoreActivity.Work w = id == null || id.length() == 0 ? null
                    : StoreActivity.readWorking(StoreDetailActivity.this).get(id);
            String sig = w == null ? null : w.text + "\t" + w.pct;
            if (sig == null ? workSig != null : !sig.equals(workSig)) {
                boolean ended = workSig != null && sig == null;
                workSig = sig;
                work = w;
                if (ended) reload();
                else showWork();
            }
            handler.postDelayed(this, 700);
        }
    };

    /** While it installs or is removed, the progress stands where the buttons were. */
    private void showWork() {
        View box = findViewById(R.id.work_box);
        if (work == null) {
            box.setVisibility(View.GONE);
            return;
        }
        findViewById(R.id.btn_a).setVisibility(View.GONE);
        findViewById(R.id.btn_b).setVisibility(View.GONE);
        box.setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.work_text)).setText(work.text);
        SweepBar bar = (SweepBar) findViewById(R.id.work_bar);
        bar.setVisibility(work.pct == -2 ? View.GONE : View.VISIBLE);
        bar.setPct(work.pct);
    }

    private void reload() {
        final int g = ++gen;
        show(entry != null ? entry : fresh(), true, false);
        new Thread(new Runnable() {
            public void run() {
                final StoreList.Entry e = fresh();
                boolean bad = false;
                try {
                    if (root != null) StoreActivity.resolveUsb(e, root);
                    else StoreActivity.resolveOnline(StoreDetailActivity.this, e);
                } catch (Throwable t) {
                    bad = true;
                    CrashLog.note("update.log", "descriptor " + e.name + ": " + t);
                }
                final boolean fail = bad;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (g == gen && !isFinishing()) show(e, false, fail);
                    }
                });
            }
        }).start();
    }

    private void show(StoreList.Entry e, boolean loading, boolean bad) {
        entry = e;
        failed = bad;
        // A Store row's icon is remembered by id; a stick's zip names its own.
        Ui.showTitleIcon(this, e.favicon.length() > 0 ? e.favicon : Icons.forId(e.id));
        Details d = new Details(this);
        if (e.isInstalled) d.installed(e.installed);
        d.compat(e.compat, e.legacy);
        d.fact(R.string.fact_version, e.version);
        d.fact(R.string.fact_published, e.published.length() > 0 ? Details.date(e.published) : "");
        // A stick's zip has no catalog size: the file's own.
        d.fact(R.string.fact_size, Details.size(e.size > 0 ? e.size
                : e.localZip.length() > 0 ? new File(e.localZip).length() : -1));
        d.id(e.id);
        // Says why a row is yellow or red: it is the text the car itself compared.
        String why = e.compat != StoreList.FULL ? e.reasons : "";
        String legacy = e.legacy ? getString(R.string.legacy_warning) : "";
        d.warning(legacy.length() > 0 && why.length() > 0 ? legacy + "\n" + why : legacy + why,
                e.compat == StoreList.NONE ? StoreActivity.RED : StoreActivity.YELLOW);
        d.lead(e.shortDesc);
        d.whatsNew(e.version, e.changelog);
        String desc = e.detailedDesc.equals(e.shortDesc) ? "" : e.detailedDesc;
        d.about(loading ? getString(R.string.loading_details) : bad ? getString(R.string.details_failed) : desc,
                !loading && !bad);
        if (!loading) d.depends(e.depends);
        d.done();
        boolean known = e.compat != StoreList.UNKNOWN && !e.locked;
        boolean differs = e.isInstalled && UpdateRule.compare(e.version, e.installed) != 0;
        Button a = (Button) findViewById(R.id.btn_a);
        Button b = (Button) findViewById(R.id.btn_b);
        if (bad || !differs) a.setText(bad ? R.string.retry : R.string.install);
        else a.setText(getString(R.string.update_to).replace("%s", e.version));
        a.setVisibility(!loading && (bad || known && (!e.isInstalled || differs)) ? View.VISIBLE : View.GONE);
        b.setText(R.string.uninstall);
        // Removing needs nothing from the portal, so a failed fetch does not hide it.
        b.setVisibility(!loading && e.isInstalled && !e.locked && (known || bad) ? View.VISIBLE : View.GONE);
        // The gap between the buttons only when both show, so a lone one stays centred.
        android.view.ViewGroup.MarginLayoutParams lp = (android.view.ViewGroup.MarginLayoutParams) a.getLayoutParams();
        int gap = b.getVisibility() == View.VISIBLE ? Math.round(16 * getResources().getDisplayMetrics().density) : 0;
        if (lp.rightMargin != gap) {
            lp.rightMargin = gap;
            a.setLayoutParams(lp);
        }
        showWork();
    }

    private void onInstall() {
        if (failed) {
            reload();
            return;
        }
        startActivity(installIntent(this, entry));
    }

    /** The Install or Update popup for a resolved row; the Store's row buttons use it too. */
    static Intent installIntent(android.content.Context c, StoreList.Entry e) {
        Intent i = DialogActivity.storeIntent(c, e);
        // An incompatible package gets the risk popup from either tab, update or not.
        if (e.compat == StoreList.NONE) {
            i.putExtra("nemesis_mode", "confirm_risk");
            i.putExtra("nemesis_risk", true);
        } else if (e.isInstalled) {
            i.putExtra("nemesis_mode", "confirm_store_update");
        } else {
            i.putExtra("nemesis_mode", "confirm_store_install");
        }
        return i;
    }

    private void onUninstall() {
        Intent ask = new Intent(this, DialogActivity.class);
        ask.putExtra("nemesis_mode", "confirm_uninstall");
        ask.putExtra("nemesis_id", entry.id);
        ask.putExtra("nemesis_message", getString(R.string.confirm_uninstall).replace("%s", entry.name));
        startActivity(ask);
    }
}
