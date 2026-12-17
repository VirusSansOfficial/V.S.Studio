package com.VirSans.VSstudio;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import androidx.appcompat.widget.PopupMenu;
import java.util.List;

public class ProjectAdapter extends ArrayAdapter<ProjectModel> {

    public interface OnProjectActionListener {
        void onOpenProject(ProjectModel project);
        void onDeleteProjectRequested(ProjectModel project);
    }

    private final OnProjectActionListener listener;

    public ProjectAdapter(Context context, List<ProjectModel> projects, OnProjectActionListener listener) {
        super(context, 0, projects);
        this.listener = listener;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ProjectModel project = getItem(position);

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_project, parent, false);
        }

        TextView textName = convertView.findViewById(R.id.textProjectName);
        TextView btnMenu = convertView.findViewById(R.id.btnProjectMenu);

        if (project != null) {
            textName.setText(project.getName());
            
            // Clicking the row opens the project
            convertView.setOnClickListener(v -> listener.onOpenProject(project));

            // Clicking 3 dots opens the menu
            btnMenu.setOnClickListener(v -> {
                PopupMenu popup = new PopupMenu(getContext(), btnMenu);
                popup.getMenu().add("Delete");
                popup.setOnMenuItemClickListener(item -> {
                    if ("Delete".equals(item.getTitle().toString())) {
                        listener.onDeleteProjectRequested(project);
                        return true;
                    }
                    return false;
                });
                popup.show();
            });
        }

        return convertView;
    }
}