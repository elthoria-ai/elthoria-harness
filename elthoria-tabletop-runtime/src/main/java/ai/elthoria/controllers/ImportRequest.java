package ai.elthoria.controllers;

import java.util.List;

public class ImportRequest<T> {
    private List<T> data;
    private String mode;

    public List<T> getData() {
        return data;
    }

    public void setData(List<T> data) {
        this.data = data;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
