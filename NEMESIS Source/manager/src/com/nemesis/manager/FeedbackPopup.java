package com.nemesis.manager;

import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

/** Feedback on a package, from My Packages or after its uninstall: good, or what is wrong. Closing one sends nothing. */
class FeedbackPopup extends Popup {
    FeedbackPopup(int text, int yes) {
        super(text, yes);
    }

    /** Not nemesis_message: after an uninstall that is still its question. */
    @Override
    String text() {
        return about(text, name);
    }

    @Override
    void yes() {
        Feedback.up(on, pending());
        on.close();
    }

    final Feedback.Pending pending() {
        return Feedback.of(id, name, ask.getStringExtra("nemesis_version"));
    }

    /** One of FeedbackRule.REASONS in words. */
    static int words(String reason) {
        if ("not_working".equals(reason)) return R.string.feedback_reason_not_working;
        if ("crashed".equals(reason)) return R.string.feedback_reason_crashed;
        if ("hard_to_use".equals(reason)) return R.string.feedback_reason_hard_to_use;
        return R.string.feedback_reason_unit_issues;
    }

    /** After an uninstall: thumbs up, Skip, thumbs down. */
    static final class Prompt extends FeedbackPopup {
        Prompt() {
            super(R.string.feedback_uninstalled, 0);
        }

        @Override
        void open() {
            on.say(text());
            thumb(R.id.button1, Glyph.THUMB_UP, R.string.feedback_up);
            on.button(R.id.button2, on.getString(R.string.feedback_skip), Btn.PLAIN);
            thumb(R.id.button3, Glyph.THUMB_DOWN, R.string.feedback_down);
        }

        private void thumb(int button, String glyph, int says) {
            View b = on.button(button, Glyph.text(on, glyph, 28, ""), Btn.PLAIN);
            if (b != null) b.setContentDescription(on.getString(says));
        }

        @Override
        void third() {
            next("feedback_down", null);
        }
    }

    /** What is wrong: one of the reasons, the user's own words, or no reason. */
    static final class Why extends FeedbackPopup {
        Why() {
            super(R.string.feedback_what_wrong, 0);
        }

        @Override
        void open() {
            LinearLayout choices = (LinearLayout) on.findViewById(R.id.feedback_choices), row = null;
            if (choices == null) { // Ui.fallbackDialog
                on.close();
                return;
            }
            on.say(text());
            on.findViewById(R.id.btn_bar).setVisibility(View.GONE);
            choices.removeAllViews();
            choices.setVisibility(View.VISIBLE);
            int all = FeedbackRule.REASONS.length + 2;
            for (int i = 0; i < all; i++) {
                if (i % 2 == 0) choices.addView(row = new LinearLayout(on));
                choice(row, i % 2, i < all - 2 ? FeedbackRule.REASONS[i] : "", i == all - 2);
            }
        }

        private void choice(LinearLayout row, int place, final String reason, final boolean own) {
            Btn b = (Btn) on.getLayoutInflater().inflate(R.layout.feedback_choice, row, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(on, 46), 1f);
            lp.topMargin = Ui.dp(on, 6);
            lp.leftMargin = Ui.dp(on, 10) * place;
            b.setText(own ? R.string.feedback_write_own : reason.length() == 0 ? R.string.feedback_skip : words(reason));
            b.look(Btn.PLAIN).setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (!here()) return; // a second tap
                    if (own) {
                        next("feedback_custom", null);
                        return;
                    }
                    Feedback.down(on, pending(), reason, "");
                    on.close();
                }
            });
            row.addView(b, lp);
        }
    }

    /** The user's own words. */
    static final class Own extends FeedbackPopup {
        private EditText field;

        Own() {
            super(R.string.feedback_what_wrong, 0);
        }

        @Override
        void open() {
            field = (EditText) on.findViewById(R.id.feedback_text);
            if (field == null) {
                on.close();
                return;
            }
            on.say(text());
            on.findViewById(R.id.feedback_custom).setVisibility(View.VISIBLE);
            field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            field.setFilters(new InputFilter[] {SettingPane.atMost(FeedbackRule.MAX_CUSTOM)});
            field.setHint(R.string.feedback_own_hint);
            field.setText("");
            on.button(R.id.button1, on.getString(R.string.feedback_send), Btn.MAIN);
            on.button(R.id.button2, on.getString(R.string.feedback_back), Btn.PLAIN);
        }

        @Override
        void yes() {
            Feedback.down(on, pending(), "", field.getText().toString().trim());
            on.close();
        }

        @Override
        void no() {
            next("feedback_down", null);
        }
    }
}
