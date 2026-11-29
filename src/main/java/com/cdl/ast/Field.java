package com.cdl.ast;

public class Field {
    private String name;
    private TypeReference typeRef;
    private Expression constraint;
    private int sourceLine;
    private int sourceColumn;
    private int sourceEndLine;
    private int sourceEndColumn;

    public Field(String name, TypeReference typeRef, Expression constraint) {
        this.name = name;
        this.typeRef = typeRef;
        this.constraint = constraint;
    }

    public String getName() { return name; }

    public TypeReference getTypeRef() { return typeRef; }

    public Expression getConstraint() { return constraint; }

    public void setSourceInfo(int line, int column, int endLine, int endColumn) {
        this.sourceLine = line;
        this.sourceColumn = column;
        this.sourceEndLine = endLine;
        this.sourceEndColumn = endColumn;
    }

    public void setSourceInfo(int line, int column) {
        setSourceInfo(line, column, 0, 0);
    }

    public int getSourceLine() { return sourceLine; }

    public int getSourceColumn() { return sourceColumn; }

    public int getSourceEndLine() { return sourceEndLine; }

    public int getSourceEndColumn() { return sourceEndColumn; }

}
