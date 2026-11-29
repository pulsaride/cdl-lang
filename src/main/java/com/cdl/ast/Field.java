package com.cdl.ast;

public class Field {
    private String name;
    private TypeReference typeRef;
    private Expression constraint;
    private int sourceLine;
    private int sourceColumn;

    public Field(String name, TypeReference typeRef, Expression constraint) {
        this.name = name;
        this.typeRef = typeRef;
        this.constraint = constraint;
    }

    public String getName() { return name; }

    public TypeReference getTypeRef() { return typeRef; }

    public Expression getConstraint() { return constraint; }

    public void setSourceInfo(int line, int column) {
        this.sourceLine = line;
        this.sourceColumn = column;
    }

    public int getSourceLine() { return sourceLine; }

    public int getSourceColumn() { return sourceColumn; }

}
