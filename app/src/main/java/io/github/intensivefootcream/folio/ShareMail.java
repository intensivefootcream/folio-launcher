package io.github.intensivefootcream.folio;

import android.content.*;
import android.os.*;
import android.text.InputFilter;
import android.view.Gravity;
import android.widget.*;

/** Text only. A share intent never writes anything until the user reviews and saves. */
public class ShareMail extends Paper {
  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    String subject = "", snippet = "";
    try {
      Intent i = getIntent();
      if (Intent.ACTION_SEND.equals(i.getAction()) && "text/plain".equals(i.getType())) {
        subject = limited(i.getCharSequenceExtra(Intent.EXTRA_SUBJECT), 180);
        snippet = limited(i.getCharSequenceExtra(Intent.EXTRA_TEXT), 2000);
      }
    } catch (RuntimeException invalid) {
      finish();
      return;
    }
    ScrollView scroll = new ScrollView(this);
    grow(root, scroll);
    LinearLayout page = col();
    scroll.addView(page);
    pad(page, Math.max(20, (width() - 560) / 2), 26);
    page.addView(title("Save to Email", 32));
    gap(page, 14);
    page.addView(
        label(
            "Review the text before saving. Only this copy lives in Folio. You can turn it into a"
                + " task later.",
            16));
    gap(page, 14);
    EditText name = input("Subject"), note = input("Paste an excerpt or a reminder");
    name.setId(R.id.subject);
    note.setId(R.id.excerpt);
    name.setFilters(new InputFilter[] {new InputFilter.LengthFilter(180)});
    note.setSingleLine(false);
    note.setLines(6);
    note.setGravity(Gravity.TOP | Gravity.START);
    note.setFilters(new InputFilter[] {new InputFilter.LengthFilter(2000)});
    name.setText(subject);
    note.setText(snippet);
    page.addView(name);
    page.addView(note);
    page.addView(label("Up to 180 characters for the subject and 2,000 for the excerpt.", 14));
    gap(page, 18);
    page.addView(
        action(
            "Save on device",
            R.drawable.mail,
            () -> {
              String text = note.getText().toString().trim(),
                  title = name.getText().toString().trim();
              if (title.isEmpty()) {
                name.setError("Enter a subject");
                return;
              }
              Item item = new Item("Mail", title);
              item.target = text;
              item.save(prefs);
              say("Saved in Folio → Email");
              finish();
            },
            true));
    page.addView(button("Cancel", 0, null, this::finish));
  }

  static String limited(CharSequence s, int size) {
    return s == null ? "" : s.subSequence(0, Math.min(size, s.length())).toString();
  }
}
