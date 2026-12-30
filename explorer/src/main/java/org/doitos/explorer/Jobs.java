// SPDX-License-Identifier: LicenseRef-REE-2.0
package org.doitos.explorer;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.doitos.explorer.core.FileOps;
import org.doitos.explorer.core.Progress;

import java.io.File;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Runs one file job at a time off the screen thread, behind a progress box with Cancel. Closing
 * the app cancels the job; running on in the background (a foreground service) is planned.
 */
final class Jobs {
    interface Job {
        /** Returns the problems to show, or an empty list. */
        List<String> run(Progress progress, FileOps.Conflicts conflicts) throws Exception;
    }

    private final Activity activity;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile boolean cancelled;
    private volatile boolean closed;
    private boolean busy;
    private AlertDialog progressBox;
    private AlertDialog question;

    Jobs(Activity activity) {
        this.activity = activity;
    }

    void start(String title, Job job, Runnable after) {
        if (busy) return;
        busy = true;
        cancelled = false;
        TextView now = Ui.text(activity, "Working…", 14, Ui.TEXT);
        int pad = Ui.dp(activity, 24);
        now.setPadding(pad, pad / 2, pad, 0);
        now.setMaxLines(2);
        progressBox = new AlertDialog.Builder(activity).setTitle(title).setView(now)
                .setNegativeButton("Cancel", null).setCancelable(false).create();
        progressBox.show();
        // Replaced after show() so that pressing Cancel does not close the box early.
        progressBox.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
            cancelled = true;
            now.setText("Cancelling…");
        });
        activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        Progress progress = new Progress() {
            private long last;

            @Override
            public void step(String name) {
                long t = System.currentTimeMillis();
                if (t - last < 100) return;
                last = t;
                activity.runOnUiThread(() -> {
                    if (!cancelled) now.setText(name);
                });
            }

            @Override
            public boolean cancelled() {
                return cancelled;
            }
        };
        worker.execute(() -> {
            List<String> problems;
            Asker asker = new Asker();
            try {
                problems = job.run(progress, asker);
            } catch (Exception e) {
                problems = List.of(cancelled ? "Cancelled" : FileOps.describe(e));
            }
            List<String> shown = problems;
            activity.runOnUiThread(() -> finish(shown, after));
        });
    }

    private void finish(List<String> problems, Runnable after) {
        busy = false;
        if (closed) return;
        progressBox.dismiss();
        activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        after.run();
        if (problems.isEmpty()) return;
        String text = String.join("\n", problems.subList(0, Math.min(12, problems.size())));
        if (problems.size() > 12) text += "\nand " + (problems.size() - 12) + " more";
        new AlertDialog.Builder(activity).setTitle("Not everything was done").setMessage(text)
                .setPositiveButton("OK", null).show();
    }

    void close() {
        closed = true;
        cancelled = true;
        if (question != null) question.dismiss();
        if (progressBox != null) progressBox.dismiss();
        worker.shutdown();
    }

    /** Asks about a name clash. The job thread waits for the answer. */
    private final class Asker implements FileOps.Conflicts {
        private final BlockingQueue<FileOps.Choice> answer = new ArrayBlockingQueue<>(1);
        private FileOps.Choice forAll;

        @Override
        public FileOps.Choice ask(File source, File existing) {
            if (forAll != null) return forAll;
            boolean[] all = {false};
            activity.runOnUiThread(() -> show(existing, all));
            try {
                while (!cancelled) {
                    FileOps.Choice choice = answer.poll(200, TimeUnit.MILLISECONDS);
                    if (choice == null) continue;
                    if (all[0]) forAll = choice;
                    return choice;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return FileOps.Choice.CANCEL;
        }

        private void show(File existing, boolean[] all) {
            if (closed) return;
            LinearLayout box = Ui.column(activity);
            int pad = Ui.dp(activity, 20);
            box.setPadding(pad, pad / 2, pad, pad / 2);
            box.addView(Ui.text(activity, "\"" + existing.getName()
                    + "\" is already there. Nothing has been changed yet.", 14, Ui.TEXT));
            CheckBox rest = new CheckBox(activity);
            rest.setText("Do the same for the rest");
            box.addView(rest);
            question = new AlertDialog.Builder(activity).setTitle("Name already used")
                    .setView(box).setCancelable(false).create();
            String[] labels = {"Keep both", "Skip", "Replace (old one goes to Trash)", "Stop"};
            FileOps.Choice[] choices = {FileOps.Choice.KEEP_BOTH, FileOps.Choice.SKIP,
                    FileOps.Choice.REPLACE, FileOps.Choice.CANCEL};
            for (int i = 0; i < labels.length; i++) {
                FileOps.Choice choice = choices[i];
                box.addView(Ui.button(activity, labels[i], v -> {
                    all[0] = rest.isChecked();
                    question.dismiss();
                    // Never blocks the screen: there is room for the one answer.
                    answer.offer(choice);
                }));
            }
            question.show();
        }
    }
}
