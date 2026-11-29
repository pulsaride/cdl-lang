grammar SirSchemaJson;

jsonDocument
    : value EOF
    ;

value
    : object
    | array
    | STRING
    | NUMBER
    | TRUE
    | FALSE
    | NULL
    ;

object
    : LBRACE (pair (COMMA pair)*)? RBRACE
    ;

pair
    : STRING COLON value
    ;

array
    : LBRACKET (value (COMMA value)*)? RBRACKET
    ;

LBRACE: '{';
RBRACE: '}';
LBRACKET: '[';
RBRACKET: ']';
COLON: ':';
COMMA: ',';
TRUE: 'true';
FALSE: 'false';
NULL: 'null';
NUMBER: '-'? ('0' | [1-9] [0-9]*) ('.' [0-9]+)? ([eE] [+-]? [0-9]+)?;
STRING: '"' ('\\' (["\\/bfnrt] | 'u' [0-9a-fA-F] [0-9a-fA-F] [0-9a-fA-F] [0-9a-fA-F]) | ~["\\\u0000-\u001F])* '"';
WS: [ \t\r\n]+ -> skip;
