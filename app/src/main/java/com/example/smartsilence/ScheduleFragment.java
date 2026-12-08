package com.example.smartsilence;

import android.app.TimePickerDialog;
import android.database.Cursor;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.*;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.*;

public class ScheduleFragment extends Fragment {

    private RecyclerView rv;
    private DatabaseHelper db;
    private final List<ScheduleItem> list = new ArrayList<>();
    private String email;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        View v = i.inflate(R.layout.fragment_schedule, c, false);
        rv = v.findViewById(R.id.rv_schedules);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        db = new DatabaseHelper(requireContext());
        email = requireActivity()
                .getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
                .getString("email", "");

        v.findViewById(R.id.btn_add_schedule).setOnClickListener(x -> showDialog(null));
        load();
        return v;
    }

    private void load() {
        list.clear();
        Cursor c = db.getAllSchedules(email);
        if (c != null) {
            try {
                while (c.moveToNext()) {
                    list.add(new ScheduleItem(
                            c.getInt(0),      // id
                            c.getString(2),    // day
                            c.getString(3),   // subject
                            c.getString(4),   // time
                            c.getLong(5),     // start_time
                            c.getLong(6)      // end_time
                    ));
                }
            } finally {
                c.close();
            }
        }
        rv.setAdapter(new ScheduleAdapter(list));
    }

    // ================= ADD / EDIT ==================

    private void showDialog(ScheduleItem item) {
        BottomSheetDialog d = new BottomSheetDialog(requireContext());
        View v = getLayoutInflater().inflate(R.layout.dialog_add_schedule, null);
        d.setContentView(v);

        Spinner day = v.findViewById(R.id.spinner_day);
        EditText subject = v.findViewById(R.id.et_subject);
        TextView time = v.findViewById(R.id.tv_selected_time);

        final int[] sh = {0}, sm = {0}, eh = {0}, em = {0};

        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"});
        day.setAdapter(dayAdapter);
        
        if (item != null) {
            // Editing existing item - set spinner to current day
            String[] days = {"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"};
            for (int i = 0; i < days.length; i++) {
                if (days[i].equals(item.day)) {
                    day.setSelection(i);
                    break;
                }
            }
            subject.setText(item.subject);
            time.setText(item.time);
        } else {
            // New item - set default selection to Monday
            day.setSelection(0);
        }

        v.findViewById(R.id.btn_pick_time).setOnClickListener(x -> {
            Calendar cal = Calendar.getInstance();
            new TimePickerDialog(requireContext(), (a,h,m)->{
                sh[0]=h; sm[0]=m;
                String startTime = String.format("%02d:%02d", h, m);
                new TimePickerDialog(requireContext(),(a2,h2,m2)->{
                    eh[0]=h2; em[0]=m2;
                    String endTime = String.format("%02d:%02d", h2, m2);
                    time.setText(startTime + " - " + endTime);
                },12,0,false).show();
            },9,0,false).show();
        });

        v.findViewById(R.id.btn_save).setOnClickListener(x->{
            String selectedDay = day.getSelectedItem() != null ? day.getSelectedItem().toString() : "Monday";
            String subjectText = subject.getText().toString().trim();
            String timeText = time.getText().toString().trim();

            // Validate input
            if (subjectText.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter a subject", Toast.LENGTH_SHORT).show();
                return;
            }

            if (timeText.equals("Not selected") || timeText.isEmpty()) {
                Toast.makeText(requireContext(), "Please select a time", Toast.LENGTH_SHORT).show();
                return;
            }

            if(item==null) {
                db.insertSchedule(email, selectedDay, subjectText, timeText, 0, 0);
            } else {
                db.updateSchedule(item.id, selectedDay, subjectText, timeText, 0, 0);
            }

            // Schedule alarm if time is selected
            if (sh[0] > 0 || sm[0] > 0 || eh[0] > 0 || em[0] > 0) {
                AlarmHelper.scheduleWeekly(
                        requireContext(),
                        selectedDay,
                        sh[0], sm[0],
                        eh[0], em[0]
                );
            }

            load();
            d.dismiss();
        });

        v.findViewById(R.id.btn_cancel).setOnClickListener(x->d.dismiss());
        d.show();
    }

    // ================= LIST ==================

    class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.H> {
        List<ScheduleItem> l;
        ScheduleAdapter(List<ScheduleItem> x){l=x;}
        public H onCreateViewHolder(ViewGroup p,int v){return new H(LayoutInflater.from(p.getContext()).inflate(R.layout.schedule_item_card,p,false));}
        public void onBindViewHolder(H h,int i){
            ScheduleItem s=l.get(i);
            h.t1.setText(s.day+" - "+s.subject);
            h.t2.setText(s.time);
            h.b.setOnClickListener(x -> {
                new android.app.AlertDialog.Builder(requireContext())
                        .setTitle("Delete class")
                        .setMessage("Remove \"" + s.subject + "\" on " + s.day + "?")
                        .setPositiveButton("Delete", (d, w) -> {
                            db.deleteSchedule(s.id);
                            load();
                            Toast.makeText(requireContext(), "Class removed", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
            h.itemView.setOnClickListener(x->showDialog(s));
        }
        public int getItemCount(){return l.size();}
        class H extends RecyclerView.ViewHolder{
            TextView t1,t2; 
            com.google.android.material.button.MaterialButton b;
            H(View v){
                super(v);
                t1=v.findViewById(R.id.tv_day_subject);
                t2=v.findViewById(R.id.tv_time);
                b=v.findViewById(R.id.btn_delete);
            }
        }
    }

    static class ScheduleItem {
        int id; String day,subject,time; long s,e;
        ScheduleItem(int i,String d,String su,String t,long s1,long e1){id=i;day=d;subject=su;time=t;s=s1;e=e1;}
    }
}
