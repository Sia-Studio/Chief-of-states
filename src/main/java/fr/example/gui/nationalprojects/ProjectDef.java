package fr.example.gui.nationalprojects;

import fr.example.effects.Effect;

import java.util.ArrayList;
import java.util.List;

public final class ProjectDef {

    private String id;
    private String icon;
    private String category;
    private int x;
    private int y;
    private int timeForCompletion;
    private boolean pauseIfUnavailable;

    private List<String> requires = new ArrayList<>();
    private List<String> opposite = new ArrayList<>();

    // ✅ NEW
    private List<Effect> onSelected = new ArrayList<>();
    private List<Effect> onCompleted = new ArrayList<>();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public int getTimeForCompletion() {
        return timeForCompletion;
    }

    public void setTimeForCompletion(int timeForCompletion) {
        this.timeForCompletion = timeForCompletion;
    }

    public boolean isPauseIfUnavailable() {
        return pauseIfUnavailable;
    }

    public void setPauseIfUnavailable(boolean pauseIfUnavailable) {
        this.pauseIfUnavailable = pauseIfUnavailable;
    }

    public List<String> getRequires() {
        return requires;
    }

    public void setRequires(List<String> requires) {
        this.requires = (requires != null) ? requires : new ArrayList<>();
    }

    public List<String> getOpposite() {
        return opposite;
    }

    public void setOpposite(List<String> opposite) {
        this.opposite = (opposite != null) ? opposite : new ArrayList<>();
    }

    // =========================================================
    // NEW : EFFECT HOOKS
    // =========================================================

    public List<Effect> getOnSelected() {
        return onSelected;
    }

    public void setOnSelected(List<Effect> onSelected) {
        this.onSelected = (onSelected != null) ? onSelected : new ArrayList<>();
    }

    public List<Effect> getOnCompleted() {
        return onCompleted;
    }

    public void setOnCompleted(List<Effect> onCompleted) {
        this.onCompleted = (onCompleted != null) ? onCompleted : new ArrayList<>();
    }
}