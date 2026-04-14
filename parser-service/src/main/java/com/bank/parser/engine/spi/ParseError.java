package com.bank.parser.engine.spi;

public class ParseError {
    private final int lineNumber;
    private final String sectionType;
    private final String errorCode;
    private final String errorMessage;
    private final String severity;
    private final String rawLine;

    public ParseError(int lineNumber, String sectionType, String errorCode, String errorMessage, String severity, String rawLine) {
        this.lineNumber = lineNumber;
        this.sectionType = sectionType;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.severity = severity;
        this.rawLine = rawLine;
    }
    public int getLineNumber() { return lineNumber; }
    public String getSectionType() { return sectionType; }
    public String getErrorCode() { return errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public String getSeverity() { return severity; }
    public String getRawLine() { return rawLine; }
}
