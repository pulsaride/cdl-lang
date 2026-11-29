package com.cdl.ast;

import java.util.Map;

public abstract class Statement {
    private int sourceLine;
    private int sourceColumn;
    private int sourceEndLine;
    private int sourceEndColumn;
    private String rawSource;

    public abstract String getId();

    public void setSourceInfo(int line, int column, int endLine, int endColumn, String rawSource) {
        this.sourceLine = line;
        this.sourceColumn = column;
        this.sourceEndLine = endLine;
        this.sourceEndColumn = endColumn;
        this.rawSource = rawSource;
    }

    public void setSourceInfo(int line, int column, String rawSource) {
        setSourceInfo(line, column, 0, 0, rawSource);
    }

    public int getSourceLine() {
        return sourceLine;
    }

    public int getSourceColumn() {
        return sourceColumn;
    }

    public int getSourceEndLine() {
        return sourceEndLine;
    }

    public int getSourceEndColumn() {
        return sourceEndColumn;
    }

    public String getRawSource() {
        return rawSource;
    }
}
