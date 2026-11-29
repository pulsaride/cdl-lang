package com.cdl.ast;

import java.util.Map;

public abstract class Statement {
    private int sourceLine;
    private int sourceColumn;
    private String rawSource;

    public abstract String getId();

    public void setSourceInfo(int line, int column, String rawSource) {
        this.sourceLine = line;
        this.sourceColumn = column;
        this.rawSource = rawSource;
    }

    public int getSourceLine() {
        return sourceLine;
    }

    public int getSourceColumn() {
        return sourceColumn;
    }

    public String getRawSource() {
        return rawSource;
    }
}
