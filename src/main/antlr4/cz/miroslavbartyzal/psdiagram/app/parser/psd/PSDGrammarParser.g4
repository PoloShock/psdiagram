parser grammar PSDGrammarParser;

options { tokenVocab=PSDGrammarLexer; }

@parser::header {
    import cz.miroslavbartyzal.psdiagram.app.global.I18n;
}

@parser::members {
    private static final java.util.regex.Pattern BAD_ESCAPE_PATTERN = java.util.regex.Pattern.compile("\\\\[^tbnrf\"'\\\\]");

    void ruleNotifyErrorListeners(String msg, String expecting, Token start, Token stop)
    {
        CommonToken token = new CommonToken(-1);
        token.setStartIndex(start.getStartIndex());
        token.setStopIndex(stop.getStopIndex());
        getErrorListenerDispatch().syntaxError(this, token, start.getLine(),
                start.getCharPositionInLine(), mixMsgWithExpected(msg, expecting), null);
    }

    void notifyErrorListenersOnPointAfter(String msg, String expecting, Token lastToken)
    {
        CommonToken token = new CommonToken(-1);
        token.setStartIndex(lastToken.getStopIndex() + 1);
        token.setStopIndex(lastToken.getStopIndex());
        getErrorListenerDispatch().syntaxError(this, token, lastToken.getLine(),
                lastToken.getStopIndex(), mixMsgWithExpected(msg, expecting), null);
    }

    void notifyErrorListenersOnPointBefore(String msg, String expecting, Token firstToken)
    {
        CommonToken token = new CommonToken(-1);
        token.setStartIndex(firstToken.getStartIndex());
        token.setStopIndex(firstToken.getStartIndex() - 1);
        getErrorListenerDispatch().syntaxError(this, token, firstToken.getLine(),
                firstToken.getStartIndex() - 1, mixMsgWithExpected(msg, expecting), null);
    }

    void notifyErrorListenersByIndex(String msg, String expecting, int startIndex, int stopIndex,
            int line, int charPositionInLine)
    {
        CommonToken token = new CommonToken(-1);
        token.setStartIndex(startIndex);
        token.setStopIndex(stopIndex);
        getErrorListenerDispatch().syntaxError(this, token, line, charPositionInLine,
                mixMsgWithExpected(msg, expecting), null);
    }

    void notifyErrorListeners(Token offendingToken, String msg, String expecting,
            RecognitionException e)
    {
        notifyErrorListeners(offendingToken, mixMsgWithExpected(msg, expecting), e);
    }

    private String mixMsgWithExpected(String msg, String expecting)
    {
        if (expecting == null || expecting.isEmpty()) {
            return msg;
        }
        return I18n.tr("psd.expected", msg, "{" + expecting + "}");
    }

    Double eval(Double left, int op, Double right)
    {
        if (left == null || right == null) {
            return null;
        }

        switch ( op ) {
            case PLUS       : return left   +   right;
            case MINUS      : return left   -   right;
            case MUL        : return left   *   right;
            case DIV        : return left   /   right;
            case FLOORDIV   : return (double)(left.intValue() / right.intValue());
            case MOD        : return left   %   right;
        }

        return null;
    }

    /**
     * Unescapes a string that contains standard Java escape sequences.
     * Edited from: https://gist.github.com/uklimaschewski/6741769
     * @param st
     *            A string optionally containing standard java escape sequences.
     * @return The translated string.
     */
    public String unescapeJavaString(String st)
    {
        StringBuilder sb = new StringBuilder(st.length());

        for (int i = 0; i < st.length(); i++) {
            char ch = st.charAt(i);
            if (ch == '\\') {
                char nextChar = (i == st.length() - 1) ? '\\' : st
                        .charAt(i + 1);

                switch (nextChar) {
                case '\\':
                    ch = '\\';
                    break;
                case 'b':
                    ch = '\b';
                    break;
                case 'f':
                    ch = '\f';
                    break;
                case 'n':
                    ch = '\n';
                    break;
                case 'r':
                    ch = '\r';
                    break;
                case 't':
                    ch = '\t';
                    break;
                case '\"':
                    ch = '\"';
                    break;
                case '\'':
                    ch = '\'';
                    break;
                }
                i++;
            }
            sb.append(ch);
        }
        return sb.toString();
    }
}

// ********** Solo Rules **********
solo_ListOf_Constants
    :   listOf_Constants_RepeatingPart* (
            constant_solo EOF
        |   EOF {notifyErrorListenersOnPointBefore(I18n.tr("psd.constants.emptyItem"), I18n.tr("psd.expect.constant"), $EOF);}
        )
    ;
listOf_Constants_RepeatingPart
    :   constant_solo COMMA
    |   COMMA {notifyErrorListenersOnPointBefore(I18n.tr("psd.constants.emptyItem"), I18n.tr("psd.expect.constant"), $COMMA);}
    ;
constant_solo
    :   constant
    // following is ambiguous but it is also the way of least resistance...
    |   expression {ruleNotifyErrorListeners(I18n.tr("psd.constants.invalid"), null, $expression.start, $expression.stop);}
    ;

solo_ListOf_NumberConstants
    :   listOf_NumberConstants_RepeatingPart* (
            constant_Number_solo EOF
        |   EOF {notifyErrorListenersOnPointBefore(I18n.tr("psd.constants.emptyItem"), I18n.tr("psd.expect.numericConstant"), $EOF);}
        )
    ;
listOf_NumberConstants_RepeatingPart
    :   constant_Number_solo COMMA
    |   COMMA {notifyErrorListenersOnPointBefore(I18n.tr("psd.constants.emptyItem"), I18n.tr("psd.expect.numericConstant"), $COMMA);}
    ;
constant_Number_solo
    :   constant_Number_Signed
    // following is ambiguous but it is also the way of least resistance...
    |   expression {ruleNotifyErrorListeners(I18n.tr("psd.constants.invalidNumeric"), null, $expression.start, $expression.stop);}
    ;

// an array that holds only constants, null and other such arrays; it may be empty
solo_ConstantArray
    :   arrayOfConstants EOF
    ;
arrayOfConstants
    :   LBRK (arrayOfConstants_Item (COMMA arrayOfConstants_Item)*)? RBRK
    ;
arrayOfConstants_Item
    :   constant
    |   NULL_LITERAL
    |   arrayOfConstants
    ;

solo_NoArrayVariableToAssignTo
    :   noArrayVariableToAssignTo_solo_part (
            EOF
        |   array_lookup_bracketsPart_multiple EOF {ruleNotifyErrorListeners(I18n.tr("psd.array.indexNotAllowed"), null, $array_lookup_bracketsPart_multiple.start, $array_lookup_bracketsPart_multiple.stop);}
        )
    ;
array_lookup_bracketsPart_multiple
    :
        arrayLookup_BracketsPart+
    ;
noArrayVariableToAssignTo_solo_part
    :   variable_Identifier
    |   constant_Number {ruleNotifyErrorListeners(I18n.tr("psd.variable.badStart"), null, $constant_Number.start, $constant_Number.stop);}
    |   cnsnt=(CONSTANT_BOOLEAN | NULL_LITERAL) {notifyErrorListeners($cnsnt, I18n.tr("psd.variable.reserved", $cnsnt.text), null, null);}
    ;

solo_VariableToAssignTo
    :   noArrayVariableToAssignTo_solo_part (
            EOF
        |   arrayLookup_BracketsPart+ EOF
        )
    ;

solo_NumericExpression
    :	numericOrString_Expression EOF
    |	numeric_Expression EOF
    |	unknownTypeValue EOF
    |   boolean_Expression EOF {ruleNotifyErrorListeners(I18n.tr("psd.unexpected.boolean"), I18n.tr("psd.expect.number"), $boolean_Expression.start, $boolean_Expression.stop);}
    |   string_Expression EOF {ruleNotifyErrorListeners(I18n.tr("psd.unexpected.string"), I18n.tr("psd.expect.number"), $string_Expression.start, $string_Expression.stop);}
    |   array_Expression EOF {ruleNotifyErrorListeners(I18n.tr("psd.unexpected.array"), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);}
    |   NULL_LITERAL EOF {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.unexpected.null"), I18n.tr("psd.expect.number"), null);}
    ;

solo_BooleanExpression
    :	boolean_Expression EOF
    |	unknownTypeValue EOF
    |	numericOrString_Expression EOF {ruleNotifyErrorListeners(I18n.tr("psd.unexpected.numberOrString"), I18n.tr("psd.expect.boolean"), $numericOrString_Expression.start, $numericOrString_Expression.stop);}
    |   numeric_Expression EOF {ruleNotifyErrorListeners(I18n.tr("psd.unexpected.number"), I18n.tr("psd.expect.boolean"), $numeric_Expression.start, $numeric_Expression.stop);}
    |   string_Expression EOF {ruleNotifyErrorListeners(I18n.tr("psd.unexpected.string"), I18n.tr("psd.expect.boolean"), $string_Expression.start, $string_Expression.stop);}
    |   array_Expression EOF {ruleNotifyErrorListeners(I18n.tr("psd.unexpected.array"), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);}
    |   NULL_LITERAL EOF {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.unexpected.null"), I18n.tr("psd.expect.boolean"), null);}
    ;

solo_StringExpression
    :	string_Expression EOF
    |	numericOrString_Expression EOF
    |	unknownTypeValue EOF
    |   boolean_Expression EOF {ruleNotifyErrorListeners(I18n.tr("psd.unexpected.boolean"), I18n.tr("psd.expect.string"), $boolean_Expression.start, $boolean_Expression.stop);}
    |   numeric_Expression EOF {ruleNotifyErrorListeners(I18n.tr("psd.unexpected.number"), I18n.tr("psd.expect.string"), $numeric_Expression.start, $numeric_Expression.stop);}
    |   array_Expression EOF {ruleNotifyErrorListeners(I18n.tr("psd.unexpected.array"), I18n.tr("psd.expect.string"), $array_Expression.start, $array_Expression.stop);}
    |   NULL_LITERAL EOF {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.unexpected.null"), I18n.tr("psd.expect.string"), null);}
    ;

solo_Expression
    :
	    expression EOF
    ;
// ***********************************************************************************
// ******************************** END OF SOLO RULES ********************************
// ***********************************************************************************

constant
    :	constant_Number_Signed
    |	CONSTANT_BOOLEAN
    |	constant_String
    ;

constant_Number returns [Double value]
    :	CONSTANT_FLOATING_POINT {$value = Double.valueOf($CONSTANT_FLOATING_POINT.text);}
    |	CONSTANT_INTEGER {$value = Double.valueOf($CONSTANT_INTEGER.text);}
    |   ERROR_CONSTANT_FLOATING_POINT_WITHOUT_FLOATING_PART {
            notifyErrorListeners($ERROR_CONSTANT_FLOATING_POINT_WITHOUT_FLOATING_PART, I18n.tr("psd.number.missingDecimals"), I18n.tr("psd.expect.digits"), null);
            $value = null;
        }
    ;

constant_Number_Signed
    :
        unaryPlusOrMinusOperator? constant_Number
    ;

constant_String
    :   CONSTANT_STRING arrayLookup_BracketsPart? {
            if ($arrayLookup_BracketsPart.ctx != null) {
                String stringWithoutQuotes = $CONSTANT_STRING.text.substring(1, $CONSTANT_STRING.text.length()-1);
                int stringLength = unescapeJavaString(stringWithoutQuotes).length();
                if (stringLength == 0) {
                    String msg = I18n.tr("psd.string.emptyIndex");
                    ruleNotifyErrorListeners(msg, null, $arrayLookup_BracketsPart.start, $arrayLookup_BracketsPart.stop);
                } else if ($arrayLookup_BracketsPart.value != null && $arrayLookup_BracketsPart.value > stringLength - 1) {
                    String msg = I18n.tr("psd.string.indexTooHigh");
                    if (stringLength == 1) {
                        msg += I18n.tr("psd.string.indexHintZero");
                    } else {
                        msg += I18n.tr("psd.string.indexHintRange", String.valueOf(stringLength-1));
                    }
                    notifyErrorListenersByIndex(msg, null, $arrayLookup_BracketsPart.start.getStartIndex()+1, $arrayLookup_BracketsPart.stop.getStopIndex()-1, $arrayLookup_BracketsPart.start.getLine(), $arrayLookup_BracketsPart.start.getCharPositionInLine()+1);
                }
            }
        }
    |   ERROR_CONSTANT_STRING_EOF {
            java.util.regex.Matcher matcher = BAD_ESCAPE_PATTERN.matcher($ERROR_CONSTANT_STRING_EOF.text);
            while (matcher.find()) {
                int parentStart = $ERROR_CONSTANT_STRING_EOF.getStartIndex();
                notifyErrorListenersByIndex(I18n.tr("psd.string.badEscape", matcher.group()), null, parentStart + matcher.start(), parentStart + matcher.end()-1, $ERROR_CONSTANT_STRING_EOF.getLine(), $ERROR_CONSTANT_STRING_EOF.getCharPositionInLine() + matcher.start());
            }
            notifyErrorListeners($ERROR_CONSTANT_STRING_EOF, I18n.tr("psd.string.missingQuote"), "'\"'", null);
        }
    |   ERROR_CONSTANT_STRING_BAD_ESCAPE arrayLookup_BracketsPart? {
            java.util.regex.Matcher matcher = BAD_ESCAPE_PATTERN.matcher($ERROR_CONSTANT_STRING_BAD_ESCAPE.text);
            while (matcher.find()) {
                int parentStart = $ERROR_CONSTANT_STRING_BAD_ESCAPE.getStartIndex();
                notifyErrorListenersByIndex(I18n.tr("psd.string.badEscape", matcher.group()), null, parentStart + matcher.start(), parentStart + matcher.end()-1, $ERROR_CONSTANT_STRING_BAD_ESCAPE.getLine(), $ERROR_CONSTANT_STRING_BAD_ESCAPE.getCharPositionInLine() + matcher.start());
            }
        }
    ;

constant_Array
    :   LBRK constant_Array_RepeatingPart* (
            expression (
                RBRK
            |   EOF {notifyErrorListeners($LBRK, I18n.tr("psd.bracket.missingSquareClose"), "']'", null);}
            )
        |   RBRK {
                if ($constant_Array_RepeatingPart.ctx != null) {
                    notifyErrorListenersOnPointBefore(I18n.tr("psd.array.emptyItem"), I18n.tr("psd.expect.anyValue"), $RBRK);
                }
            }
        |   EOF {
                Token token = $constant_Array_RepeatingPart.stop;
                if (token == null) {
                    token = $LBRK;
                }
                if ($constant_Array_RepeatingPart.ctx != null) {
                    notifyErrorListenersOnPointAfter(I18n.tr("psd.array.emptyItem"), I18n.tr("psd.expect.anyValue"), token);
                }
                notifyErrorListeners($LBRK, I18n.tr("psd.bracket.missingSquareClose"), "']'", null);
            }
        )
    ;
constant_Array_RepeatingPart
    :   expression COMMA
    |   COMMA {notifyErrorListenersOnPointBefore(I18n.tr("psd.array.emptyItem"), I18n.tr("psd.expect.anyValue"), $COMMA);}
    ;

arrayLookup_BracketsPart returns [Integer value]
    :   LBRK arrayIntegerIndex_Expression (
            RBRK {$value = $arrayIntegerIndex_Expression.value;}
        |   arrayLookup_BracketsRepeatErrorPart RBRK {
                ruleNotifyErrorListeners(I18n.tr("psd.array.indexSingleNumber"), null, $arrayLookup_BracketsRepeatErrorPart.start, $arrayLookup_BracketsRepeatErrorPart.stop);
                $value = null;
            }
        |   EOF {
                notifyErrorListeners($LBRK, I18n.tr("psd.bracket.missingSquareClose"), "']'", null);
                $value = null;
            }
        )
    |   LBRK RBRK {
            notifyErrorListenersOnPointAfter(I18n.tr("psd.array.missingIndex"), I18n.tr("psd.expect.number"), $LBRK);
            $value = null;
        }
    |   LBRK EOF {
            notifyErrorListenersOnPointAfter(I18n.tr("psd.array.missingIndex"), I18n.tr("psd.expect.number"), $LBRK);
            notifyErrorListeners($LBRK, I18n.tr("psd.bracket.missingSquareClose"), "']'", null);
            $value = null;
        }
    //|   arrayIntegerIndex_Expression RBRK {
    //        notifyErrorListeners($RBRK, I18n.tr("psd.bracket.missingSquareOpen"), "'['", null);
    //        $value = null;
    //    }
    ;
arrayLookup_BracketsRepeatErrorPart
    :   COMMA
    |   (COMMA arrayIntegerIndex_Expression)+ COMMA?
    ;

arrayIntegerIndex_Expression returns [Integer value]
    :	numericOrString_Expression {$value = null;}
    |	numeric_Expression {
            if ($numeric_Expression.value != null) {
                if ($numeric_Expression.value < 0 && $numeric_Expression.value % 1 != 0) {
                    ruleNotifyErrorListeners(I18n.tr("psd.array.indexNegativeDecimal"), null, $numeric_Expression.start, $numeric_Expression.stop);
                } else if ($numeric_Expression.value < 0) {
                    ruleNotifyErrorListeners(I18n.tr("psd.array.indexNegative"), null, $numeric_Expression.start, $numeric_Expression.stop);
                } else if ($numeric_Expression.value % 1 != 0) {
                    ruleNotifyErrorListeners(I18n.tr("psd.array.indexDecimal"), null, $numeric_Expression.start, $numeric_Expression.stop);
                }
                $value = $numeric_Expression.value.intValue();
            } else {
                $value = null;
            }
        }
    |	unknownTypeValue {$value = null;}
    |   boolean_Expression {
            ruleNotifyErrorListeners(I18n.tr("psd.unexpected.boolean"), I18n.tr("psd.expect.number"), $boolean_Expression.start, $boolean_Expression.stop);
            $value = null;
        }
    |   string_Expression {
            ruleNotifyErrorListeners(I18n.tr("psd.unexpected.string"), I18n.tr("psd.expect.number"), $string_Expression.start, $string_Expression.stop);
            $value = null;
        }
    |   array_Expression {
            ruleNotifyErrorListeners(I18n.tr("psd.unexpected.array"), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);
            $value = null;
        }
    |   NULL_LITERAL {
            notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.unexpected.null"), I18n.tr("psd.expect.number"), null);
            $value = null;
        }
    ;

variableOrProperty
    :	variableOrProperty_WithoutConstants
    |   (	constant_String
	    |   LPAR string_Expression RPAR arrayLookup_BracketsPart?
		|	LPAR numericOrString_Expression RPAR arrayLookup_BracketsPart?
		)
		DOT variableOrProperty_AfterDotPart? variableOrProperty_RightPart* {
		    if ($variableOrProperty_AfterDotPart.ctx == null) {
		        notifyErrorListenersOnPointAfter(I18n.tr("psd.dot.missingIdentifier"), I18n.tr("psd.expect.identifier"), $DOT);
		    }
		}
	|	array_Expression variableOrProperty_RightPart+
    |	LPAR variableOrProperty (
            RPAR variableOrProperty_RightPart*
        |	EOF {notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);}
        )
    ;

variableOrProperty_AfterDotPart
    :	variable_Identifier
    |   constant_Number {ruleNotifyErrorListeners(I18n.tr("psd.variable.badStart"), null, $constant_Number.start, $constant_Number.stop);}
    |   cnsnt=(CONSTANT_BOOLEAN | NULL_LITERAL) {notifyErrorListeners($cnsnt, I18n.tr("psd.variable.reserved", $cnsnt.text), null, null);}
    ;

variableOrProperty_RightPart
    :	arrayLookup_BracketsPart
    |	DOT variableOrProperty_AfterDotPart
    |	DOT {notifyErrorListenersOnPointAfter(I18n.tr("psd.dot.missingIdentifier"), I18n.tr("psd.expect.identifier"), $DOT);}
    ;

variableOrProperty_WithoutConstants
    :
        variable_Identifier variableOrProperty_RightPart*
    |   constant_Number variableOrProperty_RightPart+ {ruleNotifyErrorListeners(I18n.tr("psd.variable.badStart"), null, $constant_Number.start, $constant_Number.stop);}
    |   cnsnt=(CONSTANT_BOOLEAN | NULL_LITERAL) variableOrProperty_RightPart+ {notifyErrorListeners($cnsnt, I18n.tr("psd.variable.reserved", $cnsnt.text), null, null);}
    ;

variable_Identifier
    :   INDENTIFIER
    |   ERROR_INDENTIFIER_INSIDE {notifyErrorListeners($ERROR_INDENTIFIER_INSIDE, I18n.tr("psd.variable.badChars"), null, null);}
    |   ERROR_INDENTIFIER_BEGINNING {notifyErrorListeners($ERROR_INDENTIFIER_BEGINNING, I18n.tr("psd.variable.badStart"), null, null);}
    |   RESERVED_WORD {notifyErrorListeners($RESERVED_WORD, I18n.tr("psd.variable.reserved", $RESERVED_WORD.text), null, null);}
    ;

functionReturnValue
    :   variableOrProperty LPAR (
            (function_Parentheses_RepeatingPart* expression)? (
                RPAR arrayLookup_BracketsPart* function_suffix?
            |   EOF {notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);}
            )
        |   function_Parentheses_RepeatingPart+ (
                RPAR arrayLookup_BracketsPart* function_suffix? {notifyErrorListenersOnPointBefore(I18n.tr("psd.call.emptyParameter"), I18n.tr("psd.expect.anyValue"), $RPAR);}
            |   EOF {
                    notifyErrorListenersOnPointBefore(I18n.tr("psd.call.emptyParameter"), I18n.tr("psd.expect.anyValue"), $EOF);
                    notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);
                }
            )
        )
    |	LPAR functionReturnValue (
            RPAR arrayLookup_BracketsPart* function_suffix? // (l()).l()
        |	EOF {notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);}
        )
    |   LPAR function_Parentheses_RepeatingPart+ expression? (
            RPAR arrayLookup_BracketsPart* function_suffix? {
                notifyErrorListenersOnPointBefore(I18n.tr("psd.call.missingFunction"), I18n.tr("psd.expect.identifier"), $LPAR);
                if ($expression.ctx == null) {
                    notifyErrorListenersOnPointBefore(I18n.tr("psd.call.emptyParameter"), I18n.tr("psd.expect.anyValue"), $RPAR);
                }
            }
        |   EOF {
                notifyErrorListenersOnPointBefore(I18n.tr("psd.call.missingFunction"), I18n.tr("psd.expect.identifier"), $LPAR);
                if ($expression.ctx == null) {
                    notifyErrorListenersOnPointBefore(I18n.tr("psd.call.emptyParameter"), I18n.tr("psd.expect.anyValue"), $EOF);
                }
                notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);
            }
        )
    ;

function_WithoutConstants
    :   variableOrProperty_WithoutConstants (
            LPAR (function_Parentheses_RepeatingPart* expression)? (
                RPAR arrayLookup_BracketsPart* function_suffix?
            |   EOF {notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);}
            )
        |   // above (= this alternative block) is optional
        |   LPAR function_Parentheses_RepeatingPart+ (
                RPAR arrayLookup_BracketsPart* function_suffix? {notifyErrorListenersOnPointBefore(I18n.tr("psd.call.emptyParameter"), I18n.tr("psd.expect.anyValue"), $RPAR);}
            |   EOF {
                    notifyErrorListenersOnPointBefore(I18n.tr("psd.call.emptyParameter"), I18n.tr("psd.expect.anyValue"), $EOF);
                    notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);
                }
            )
        )
    |   LPAR function_Parentheses_RepeatingPart* expression? (
            RPAR arrayLookup_BracketsPart* function_suffix? {
                if ($function_Parentheses_RepeatingPart.ctx != null || $expression.ctx != null) {
                    notifyErrorListenersOnPointBefore(I18n.tr("psd.call.missingFunction"), I18n.tr("psd.expect.identifier"), $LPAR);
                } else {
                    notifyErrorListenersOnPointBefore(I18n.tr("psd.call.missingProcedure"), I18n.tr("psd.expect.identifier"), $LPAR);
                }
                if ($expression.ctx == null && $function_Parentheses_RepeatingPart.ctx != null) {
                    notifyErrorListenersOnPointBefore(I18n.tr("psd.call.emptyParameter"), I18n.tr("psd.expect.anyValue"), $RPAR);
                }
            }
        |   EOF {
                if ($function_Parentheses_RepeatingPart.ctx != null || $expression.ctx != null) {
                    notifyErrorListenersOnPointBefore(I18n.tr("psd.call.missingFunction"), I18n.tr("psd.expect.identifier"), $LPAR);
                } else {
                    notifyErrorListenersOnPointBefore(I18n.tr("psd.call.missingProcedure"), I18n.tr("psd.expect.identifier"), $LPAR);
                }
                if ($expression.ctx == null && $function_Parentheses_RepeatingPart.ctx != null) {
                    notifyErrorListenersOnPointBefore(I18n.tr("psd.call.emptyParameter"), I18n.tr("psd.expect.anyValue"), $EOF);
                }
                notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);
            }
        )
    ;

function_Parentheses_RepeatingPart
    :   expression COMMA
    |   COMMA {notifyErrorListenersOnPointBefore(I18n.tr("psd.call.emptyParameter"), I18n.tr("psd.expect.anyValue"), $COMMA);}
    ;

function_suffix
    :
        DOT function_WithoutConstants? {
          if ($function_WithoutConstants.ctx == null) {
              notifyErrorListenersOnPointAfter(I18n.tr("psd.dot.missingIdentifier"), I18n.tr("psd.expect.identifier"), $DOT);
          }
      }
    ;

unknownTypeValue
    :	functionReturnValue
    |	variableOrProperty
    |   LPAR EOF {
            notifyErrorListenersOnPointAfter(I18n.tr("psd.parentheses.missingValue"), I18n.tr("psd.expect.anyValue"), $LPAR);
            notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);
        }
    |   LPAR RPAR {notifyErrorListenersOnPointAfter(I18n.tr("psd.parentheses.missingValueNested"), I18n.tr("psd.expect.anyValue"), $LPAR);}
    ;

expression
    :
        // This order is needed to respect throughout the grammar!
        // However, longestOf is sometimes needed as:
        // (String || NumericOrString) & Boolean expressions can still colide:
        //      - "" = "" a+a = ""
        //      - a+a = ""
        //      - true + ""
        // StringOrNumeric & Numeric expressions can still colide:
        //	- prom + 1 - 1 -> here Numeric should be first
        //	- 1 + 1 + prom -> here StringOrNumeric should be first
        boolean_Expression
    |	string_Expression
    |	numericOrString_Expression
    |	numeric_Expression
    |	unknownTypeValue
    |	array_Expression
    |   NULL_LITERAL
    ;

array_Expression
    :	constant_Array
    |	LPAR array_Expression (
            RPAR
        |	EOF {notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);}
        )
    ;

boolean_Expression
    :
        conditionalOr_Expression
    ;

numeric_Expression returns [Double value]
    :
        additive_Expression {$value = $additive_Expression.value;}
    ;

// todo prevencne:
//  - zase procistit a zrychlit uzavorkovanim opakujicich se pravidel
//  - projdi vzdycky findem tenhle regex (najde kde jsem omylem povolil prazdny retez): \(\s*\|
//  - odkomentuj ambiguous vetve (napr list of constants)
// todo az budu mit hotovy i parsing promennych do jejich typů, dát hint ze v PSD nejde cislo konvertovat do logicke hodnoty (if (1), 1 & 2, ...)
// todo az bude antlr schopny resit vzajemne rekurze, tak pridat hint pri dvou hodnotach bez operatoru (do unknown value - pujdou tam vsechny?)


string_Expression
	:	(   numeric_Expression PLUS atomic_String_Expression
	    |   numericOrString_Expression PLUS (atomic_String_Expression | unary_Boolean_Expression | NULL_LITERAL)
	    |   string_Expression_InCommon
	    ) string_Expression_RightPart*
    ;

string_Expression_Without_Numeric_And_NumericOrString_Prefix
	:	(   numericOrString_Expression_Without_Numeric_Prefix PLUS (atomic_String_Expression | unary_Boolean_Expression | NULL_LITERAL)
        |   string_Expression_InCommon
        ) string_Expression_RightPart*
    ;

string_Expression_InCommon
    :   atomic_String_Expression
    |	(unary_Boolean_Expression | NULL_LITERAL) PLUS (atomic_String_Expression | numericOrString_Expression_WithParetheses | unknownTypeValue)
    |	unknownTypeValue PLUS (atomic_String_Expression | unary_Boolean_Expression | NULL_LITERAL)
	|   PLUS atomic_String_Expression {notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeft", $PLUS.text), I18n.tr("psd.expect.plusOperandString"), $PLUS);}
    ;

    /**
     * Used once the part before this is known to be a string.
     * <p>
     * @return
     */
string_Expression_RightPart
	:   PLUS (
	        atomic_String_Expression
        |	numericOrString_Expression_WithParetheses
        |	unary_Boolean_Expression
        |	multiplicative_Expression
        |	unknownTypeValue
        |   NULL_LITERAL
        // wrong combinations follow
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.arrayRightToString", $PLUS.text), I18n.tr("psd.expect.plusOperandString"), $array_Expression.start, $array_Expression.stop);}
        |   {notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRight", $PLUS.text), I18n.tr("psd.expect.plusOperandString"), $PLUS);}
        )
    ;

atomic_String_Expression
	:	constant_String
    |	LPAR numericOrString_Expression RPAR arrayLookup_BracketsPart // this has to be a plain String because of the array lookup
    |	LPAR string_Expression (
            RPAR arrayLookup_BracketsPart?
        |	EOF {notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);}
        )
    ;

numericOrString_Expression
	:	numeric_Expression PLUS (
	        (numericOrString_Expression_WithParetheses | unknownTypeValue)
	    |   {notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRight", $PLUS.text), I18n.tr("psd.expect.numberOrString"), $PLUS);}
	    // wrong combinations follow
        |   unary_Boolean_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.numberBoolean", $PLUS.text, $PLUS.text), I18n.tr("psd.expect.numberOrString"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);}
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.numberArray", $PLUS.text, $PLUS.text), I18n.tr("psd.expect.numberOrString"), $array_Expression.start, $array_Expression.stop);}
        |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.plus.numberNull", $PLUS.text, $PLUS.text), I18n.tr("psd.expect.numberOrString"), null);}
	    ) numericOrString_Expression_RightPart*
    |	numericOrString_Expression_Without_Numeric_Prefix
    ;

numericOrString_Expression_Without_Numeric_Prefix
	:	unknownTypeValue numericOrString_Expression_RightPart+
	|   PLUS unknownTypeValue numericOrString_Expression_RightPart* // Will not be used because PLUS can't exist because of the UNARY_PLUS_OR_MINUS_OPERATOR token. Leaving it here anyway....
        {
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeft", $PLUS.text), I18n.tr("psd.expect.plusOperandNumber"), $PLUS);
        }
    |	numericOrString_Expression_WithParetheses numericOrString_Expression_RightPart*
    |   PLUS numericOrString_Expression_RightPart* {notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeft", $PLUS.text), I18n.tr("psd.expect.plusOperandNumber"), $PLUS); notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRight", $PLUS.text), I18n.tr("psd.expect.plusOperandNumber"), $PLUS);}  // Will not be used because PLUS can't exist because of the UNARY_PLUS_OR_MINUS_OPERATOR token. Leaving it here anyway....
    // wrong combinations follow
    |   PLUS multiplicative_Expression numericOrString_Expression_RightPart* // Will not be used because PLUS can't exist because of the UNARY_PLUS_OR_MINUS_OPERATOR token. Leaving it here anyway....
        {
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeft", $PLUS.text), I18n.tr("psd.expect.numberOrString"), $PLUS);
        }

    |   unary_Boolean_Expression PLUS (
            multiplicative_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.booleanNumber", $PLUS.text, $PLUS.text), I18n.tr("psd.expect.stringOrLeftNumber"), $multiplicative_Expression.start, $multiplicative_Expression.stop);}
        |   unary_Boolean_Expression {notifyErrorListeners($PLUS, I18n.tr("psd.plus.booleanBoolean", $PLUS.text, $PLUS.text), I18n.tr("psd.expect.afterBoolean"), null);}
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.booleanArray", $PLUS.text, $PLUS.text), I18n.tr("psd.expect.string"), $array_Expression.start, $array_Expression.stop);}
        |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.plus.booleanNull", $PLUS.text, $PLUS.text), I18n.tr("psd.expect.string"), null);}
        |   {notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightString", $PLUS.text), I18n.tr("psd.expect.string"), $PLUS);}
        ) numericOrString_Expression_RightPart*
    |   PLUS unary_Boolean_Expression numericOrString_Expression_RightPart* {notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftString", $PLUS.text), I18n.tr("psd.expect.string"), $PLUS);}

    |   array_Expression PLUS (
            multiplicative_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.arrayNumber", $PLUS.text), null, $PLUS, $multiplicative_Expression.stop);}
        |   unary_Boolean_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.arrayBoolean", $PLUS.text), null, $PLUS, $unary_Boolean_Expression.stop);}
        |   atomic_String_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.arrayString", $PLUS.text), null, $PLUS, $atomic_String_Expression.stop);}
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.arrayArray", $PLUS.text), null, $PLUS, $array_Expression.stop);}
        |   unknownTypeValue {ruleNotifyErrorListeners(I18n.tr("psd.plus.arrayLeftAny", $PLUS.text), null, $PLUS, $unknownTypeValue.stop);}
        |   numericOrString_Expression_WithParetheses {ruleNotifyErrorListeners(I18n.tr("psd.plus.arrayLeftAny", $PLUS.text), null, $PLUS, $numericOrString_Expression_WithParetheses.stop);}
        |   NULL_LITERAL {notifyErrorListeners($PLUS, I18n.tr("psd.plus.arrayNull", $PLUS.text), "'=', '!='", null);}
        |   {
                notifyErrorListeners($PLUS, I18n.tr("psd.plus.arrayLeftAny", $PLUS.text), "'=', '!='", null);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRight", $PLUS.text), I18n.tr("psd.expect.plusOperandString"), $PLUS);
            }
        ) numericOrString_Expression_RightPart*
    |   PLUS array_Expression numericOrString_Expression_RightPart* // Will not be used because PLUS can't exist because of the UNARY_PLUS_OR_MINUS_OPERATOR token. Leaving it here anyway....
        {
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeft", $PLUS.text), I18n.tr("psd.expect.plusOperandString"), $PLUS);
            notifyErrorListeners($PLUS, I18n.tr("psd.plus.arrayRightAny", $PLUS.text), "'=', '!='", null);
        }

    |   PLUS numericOrString_Expression_WithParetheses numericOrString_Expression_RightPart* // Will not be used because PLUS can't exist because of the UNARY_PLUS_OR_MINUS_OPERATOR token. Leaving it here anyway....
        {
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeft", $PLUS.text), I18n.tr("psd.expect.plusOperandNumber"), $PLUS);
        }

    |   NULL_LITERAL PLUS (
            multiplicative_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.nullNumber", $PLUS.text, $PLUS.text), I18n.tr("psd.expect.string"), $multiplicative_Expression.start, $multiplicative_Expression.stop);}
        |   unary_Boolean_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.nullBoolean", $PLUS.text, $PLUS.text), I18n.tr("psd.expect.string"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);}
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.nullArray", $PLUS.text), I18n.tr("psd.expect.string"), $array_Expression.start, $array_Expression.stop);}
        |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.plus.nullNull", $PLUS.text, $PLUS.text), I18n.tr("psd.expect.string"), null);}
        |   {notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightString", $PLUS.text), I18n.tr("psd.expect.string"), $PLUS);}
        ) numericOrString_Expression_RightPart*
    |   PLUS NULL_LITERAL numericOrString_Expression_RightPart*
        {
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftString", $PLUS.text), I18n.tr("psd.expect.string"), $PLUS);
        }
    ;

numericOrString_Expression_WithParetheses
	:   LPAR numericOrString_Expression (
	        RPAR
        |   EOF {notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);}
        )
    ;

numericOrString_Expression_RightPart
	:	PLUS (
            numericOrString_Expression_WithParetheses
        |	multiplicative_Expression
        |	unknownTypeValue
        // wrong combinations follow
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.plus.arrayRightAny", $PLUS.text), I18n.tr("psd.expect.plusOperandNumber"), $array_Expression.start, $array_Expression.stop);}
        )
    |   PLUS {notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRight", $PLUS.text), I18n.tr("psd.expect.plusOperandNumber"), $PLUS);}
    ;

conditionalOr_Expression
	:
		conditionalOr_Expression_LeftPart conditionalOr_Expression_RightPart*
    ;

/**
 * Used to determine a valid expression of its type, even if used solely
 * <p>
 * @return
 */
conditionalOr_Expression_LeftPart
	:	conditionalAnd_Expression
    |	unknownTypeValue? OR {
            String errorHeader = I18n.tr("psd.or.booleansOnly", $OR.text);
            if ($unknownTypeValue.ctx == null) {
                notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftBoolean", $OR.text), I18n.tr("psd.expect.boolean"), $OR);
            }
        } (
            (conditionalAnd_Expression | unknownTypeValue)
        |   {
                String msg = I18n.tr("psd.operator.missingRightBoolean", $OR.text);
                notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.boolean"), $OR);
            }
        // wrong combinations follow
        |   numeric_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightNumber", errorHeader), I18n.tr("psd.expect.boolean"), $numeric_Expression.start, $numeric_Expression.stop);}
        |   string_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString", errorHeader), I18n.tr("psd.expect.boolean"), $string_Expression.start, $string_Expression.stop);}
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_orItems", errorHeader), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);}
        |   numericOrString_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightNumberOrString", errorHeader), I18n.tr("psd.expect.boolean"), $numericOrString_Expression.start, $numericOrString_Expression.stop);}
        |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.boolean"), null);}
        )
    // wrong combinations follow
    |   numeric_Expression OR {
            String errorHeader = I18n.tr("psd.or.booleansOnly", $OR.text);
        } (
            (conditionalAnd_Expression | unknownTypeValue) {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumber", errorHeader), I18n.tr("psd.expect.boolean"), $numeric_Expression.start, $numeric_Expression.stop);}
        |   numeric_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNumber_rightNumber", errorHeader), "'=', '!=', '>', '<', '>=', '<=', '+', '-', '*', '/', '//', '%'", null);}
        |   string_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNumber_rightString", errorHeader), "'+'", null);}
        |   array_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNumber_rightArray", errorHeader), null, null);}
        |   numericOrString_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNumber_rightNumberOrString", errorHeader), "'=', '!=', '>', '<', '>=', '<=', '+', '-', '*', '/', '//', '%'", null);}
        |   NULL_LITERAL {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNumber_rightNull", errorHeader), null, null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumber", errorHeader), I18n.tr("psd.expect.boolean"), $numeric_Expression.start, $numeric_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightBoolean", $OR.text), I18n.tr("psd.expect.boolean"), $OR);
            }
        )
    |   string_Expression OR {
            String errorHeader = I18n.tr("psd.or.booleansOnly", $OR.text);
        } (
            (conditionalAnd_Expression | unknownTypeValue) {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString_orToString", errorHeader), I18n.tr("psd.expect.boolean"), $string_Expression.start, $string_Expression.stop);}
        |   numeric_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftString_rightNumber", errorHeader), "'+'", null);}
        |   string_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftString_rightString", errorHeader), "'=', '!=', '+'", null);}
        |   array_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftString_rightArray", errorHeader), null, null);}
        |   numericOrString_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftString_rightNumberOrString", errorHeader), "'=', '!=', '+'", null);}
        |   NULL_LITERAL {notifyErrorListeners($OR, I18n.tr("psd.sides.leftString_rightNull", errorHeader), "'=', '!=', '+'", null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString", errorHeader), I18n.tr("psd.expect.boolean"), $string_Expression.start, $string_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightBoolean", $OR.text), I18n.tr("psd.expect.boolean"), $OR);
            }
        )
    |   array_Expression OR {
           String errorHeader = I18n.tr("psd.or.booleansOnly", $OR.text);
       } (
           (conditionalAnd_Expression | unknownTypeValue) {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftArray_orItems", errorHeader), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);}
       |   numeric_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftArray_rightNumber", errorHeader), null, null);}
       |   string_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftArray_rightString", errorHeader), null, null);}
       |   array_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftArray_rightArray_orPairwise", errorHeader), null, null);}
       |   numericOrString_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftArray_rightNumberOrString", errorHeader), null, null);}
       |   NULL_LITERAL {notifyErrorListeners($OR, I18n.tr("psd.sides.leftArray_rightNull", errorHeader), "'=', '!='", null);}
       |   {
               ruleNotifyErrorListeners(I18n.tr("psd.sides.leftArray", errorHeader), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);
               notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightBoolean", $OR.text), I18n.tr("psd.expect.boolean"), $OR);
           }
       )
    |   numericOrString_Expression OR {
            String errorHeader = I18n.tr("psd.or.booleansOnly", $OR.text);
        } (
            (conditionalAnd_Expression | unknownTypeValue) {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumberOrString", errorHeader), I18n.tr("psd.expect.boolean"), $numericOrString_Expression.start, $numericOrString_Expression.stop);}
        |   numeric_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNumberOrString_rightNumber", errorHeader), "'=', '!=', '>', '<', '>=', '<=', '+', '-', '*', '/', '//', '%'", null);}
        |   string_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNumberOrString_rightString", errorHeader), "'=', '!=', '+'", null);}
        |   array_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNumberOrString_rightArray", errorHeader), null, null);}
        |   numericOrString_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNumberOrString_rightNumberOrString", errorHeader), "'=', '!=', '>', '<', '>=', '<=', '+', '-', '*', '/', '//', '%'", null);}
        |   NULL_LITERAL {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNumberOrString_rightNull", errorHeader), "'=', '!=', '+'", null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumberOrString", errorHeader), I18n.tr("psd.expect.boolean"), $numericOrString_Expression.start, $numericOrString_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightBoolean", $OR.text), I18n.tr("psd.expect.boolean"), $OR);
            }
        )
    |   NULL_LITERAL OR {
            String errorHeader = I18n.tr("psd.or.booleansOnly", $OR.text);
        } (
            (conditionalAnd_Expression | unknownTypeValue) {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.leftNull", errorHeader), I18n.tr("psd.expect.boolean"), null);}
        |   numeric_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNull_rightNumber", errorHeader), null, null);}
        |   string_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNull_rightString", errorHeader), "'=', '!=', '+'", null);}
        |   array_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNull_rightArray", errorHeader), "'=', '!='", null);}
        |   numericOrString_Expression {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNull_rightNumberOrString", errorHeader), "'=', '!=', '+'", null);}
        |   NULL_LITERAL {notifyErrorListeners($OR, I18n.tr("psd.sides.leftNull_rightNull", errorHeader), "'=', '!='", null);}
        |   {
                notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.leftNull", errorHeader), I18n.tr("psd.expect.boolean"), null);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightBoolean", $OR.text), I18n.tr("psd.expect.boolean"), $OR);
            }
        )
    ;

conditionalOr_Expression_RightPart
    :   OR {
            String errorHeader = I18n.tr("psd.or.booleansOnly", $OR.text);
        } (
            (conditionalAnd_Expression | unknownTypeValue)
        |   {
                String msg = I18n.tr("psd.operator.missingRightBoolean", $OR.text);
                notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.boolean"), $OR);
            }
        // wrong combinations follow
        |   numeric_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightNumber", errorHeader), I18n.tr("psd.expect.boolean"), $numeric_Expression.start, $numeric_Expression.stop);}
        |   string_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString", errorHeader), I18n.tr("psd.expect.boolean"), $string_Expression.start, $string_Expression.stop);}
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_orItems", errorHeader), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);}
        |   numericOrString_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightNumberOrString", errorHeader), I18n.tr("psd.expect.boolean"), $numericOrString_Expression.start, $numericOrString_Expression.stop);}
        |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.boolean"), null);}
        )
    ;

conditionalAnd_Expression
	:
        conditionalAnd_Expression_LeftPart conditionalAnd_Expression_RightPart*
    ;

conditionalAnd_Expression_LeftPart
	:	equality_Expression
    |	unknownTypeValue? AND {
            String errorHeader = I18n.tr("psd.and.booleansOnly", $AND.text);
            if ($unknownTypeValue.ctx == null) {
                notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftBoolean", $AND.text), I18n.tr("psd.expect.boolean"), $AND);
            }
        } (
            (equality_Expression | unknownTypeValue)
        |   {
                String msg = I18n.tr("psd.operator.missingRightBoolean", $AND.text);
                notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.boolean"), $AND);
            }
        // wrong combinations follow
        |   numeric_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightNumber", errorHeader), I18n.tr("psd.expect.boolean"), $numeric_Expression.start, $numeric_Expression.stop);}
        |   string_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString", errorHeader), I18n.tr("psd.expect.boolean"), $string_Expression.start, $string_Expression.stop);}
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_andItems", errorHeader), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);}
        |   numericOrString_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightNumberOrString", errorHeader), I18n.tr("psd.expect.boolean"), $numericOrString_Expression.start, $numericOrString_Expression.stop);}
        |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.boolean"), null);}
        )
    // wrong combinations follow
    |   numeric_Expression AND {
            String errorHeader = I18n.tr("psd.and.booleansOnly", $AND.text);
        } (
            (equality_Expression | unknownTypeValue) {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumber", errorHeader), I18n.tr("psd.expect.boolean"), $numeric_Expression.start, $numeric_Expression.stop);}
        |   numeric_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNumber_rightNumber", errorHeader), "'=', '!=', '>', '<', '>=', '<=', '+', '-', '*', '/', '//', '%'", null);}
        |   string_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNumber_rightString", errorHeader), "'+'", null);}
        |   array_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNumber_rightArray", errorHeader), null, null);}
        |   numericOrString_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNumber_rightNumberOrString", errorHeader), "'=', '!=', '>', '<', '>=', '<=', '+', '-', '*', '/', '//', '%'", null);}
        |   NULL_LITERAL {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNumber_rightNull", errorHeader), null, null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumber", errorHeader), I18n.tr("psd.expect.boolean"), $numeric_Expression.start, $numeric_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightBoolean", $AND.text), I18n.tr("psd.expect.boolean"), $AND);
            }
        )
    |   string_Expression AND {
            String errorHeader = I18n.tr("psd.and.booleansOnly", $AND.text);
        } (
            (equality_Expression | unknownTypeValue) {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString_andToString", errorHeader), I18n.tr("psd.expect.boolean"), $string_Expression.start, $string_Expression.stop);}
        |   numeric_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftString_rightNumber", errorHeader), "'+'", null);}
        |   string_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftString_rightString", errorHeader), "'=', '!=', '+'", null);}
        |   array_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftString_rightArray", errorHeader), null, null);}
        |   numericOrString_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftString_rightNumberOrString", errorHeader), "'=', '!=', '+'", null);}
        |   NULL_LITERAL {notifyErrorListeners($AND, I18n.tr("psd.sides.leftString_rightNull", errorHeader), "'=', '!=', '+'", null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString", errorHeader), I18n.tr("psd.expect.boolean"), $string_Expression.start, $string_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightBoolean", $AND.text), I18n.tr("psd.expect.boolean"), $AND);
            }
        )
    |   array_Expression AND {
           String errorHeader = I18n.tr("psd.and.booleansOnly", $AND.text);
       } (
           (equality_Expression | unknownTypeValue) {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftArray_andItems", errorHeader), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);}
       |   numeric_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftArray_rightNumber", errorHeader), null, null);}
       |   string_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftArray_rightString", errorHeader), null, null);}
       |   array_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftArray_rightArray_andPairwise", errorHeader), null, null);}
       |   numericOrString_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftArray_rightNumberOrString", errorHeader), null, null);}
       |   NULL_LITERAL {notifyErrorListeners($AND, I18n.tr("psd.sides.leftArray_rightNull", errorHeader), "'=', '!='", null);}
       |   {
               ruleNotifyErrorListeners(I18n.tr("psd.sides.leftArray", errorHeader), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);
               notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightBoolean", $AND.text), I18n.tr("psd.expect.boolean"), $AND);
           }
       )
    |   numericOrString_Expression AND {
            String errorHeader = I18n.tr("psd.and.booleansOnly", $AND.text);
        } (
            (equality_Expression | unknownTypeValue) {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumberOrString", errorHeader), I18n.tr("psd.expect.boolean"), $numericOrString_Expression.start, $numericOrString_Expression.stop);}
        |   numeric_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNumberOrString_rightNumber", errorHeader), "'=', '!=', '>', '<', '>=', '<=', '+', '-', '*', '/', '//', '%'", null);}
        |   string_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNumberOrString_rightString", errorHeader), "'=', '!=', '+'", null);}
        |   array_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNumberOrString_rightArray", errorHeader), null, null);}
        |   numericOrString_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNumberOrString_rightNumberOrString", errorHeader), "'=', '!=', '>', '<', '>=', '<=', '+', '-', '*', '/', '//', '%'", null);}
        |   NULL_LITERAL {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNumberOrString_rightNull", errorHeader), "'=', '!=', '+'", null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumberOrString", errorHeader), I18n.tr("psd.expect.boolean"), $numericOrString_Expression.start, $numericOrString_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightBoolean", $AND.text), I18n.tr("psd.expect.boolean"), $AND);
            }
        )
    |   NULL_LITERAL AND {
            String errorHeader = I18n.tr("psd.and.booleansOnly", $AND.text);
        } (
            (equality_Expression | unknownTypeValue) {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.leftNull", errorHeader), I18n.tr("psd.expect.boolean"), null);}
        |   numeric_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNull_rightNumber", errorHeader), null, null);}
        |   string_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNull_rightString", errorHeader), "'=', '!=', '+'", null);}
        |   array_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNull_rightArray", errorHeader), "'=', '!='", null);}
        |   numericOrString_Expression {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNull_rightNumberOrString", errorHeader), "'=', '!=', '+'", null);}
        |   NULL_LITERAL {notifyErrorListeners($AND, I18n.tr("psd.sides.leftNull_rightNull", errorHeader), "'=', '!='", null);}
        |   {
                notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.leftNull", errorHeader), I18n.tr("psd.expect.boolean"), null);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightBoolean", $AND.text), I18n.tr("psd.expect.boolean"), $AND);
            }
        )
    ;

conditionalAnd_Expression_RightPart
    :   AND {
            String errorHeader = I18n.tr("psd.and.booleansOnly", $AND.text);
        } (
            (equality_Expression | unknownTypeValue)
        |   {
                String msg = I18n.tr("psd.operator.missingRightBoolean", $AND.text);
                notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.boolean"), $AND);
            }
        // wrong combinations follow
        |   numeric_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightNumber", errorHeader), I18n.tr("psd.expect.boolean"), $numeric_Expression.start, $numeric_Expression.stop);}
        |   string_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString", errorHeader), I18n.tr("psd.expect.boolean"), $string_Expression.start, $string_Expression.stop);}
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_andItems", errorHeader), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);}
        |   numericOrString_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightNumberOrString", errorHeader), I18n.tr("psd.expect.boolean"), $numericOrString_Expression.start, $numericOrString_Expression.stop);}
        |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.boolean"), null);}
        )
    ;

equality_Expression
	:
        equality_Expression_LeftPart equality_Expression_RightPart*
    ;

equality_Expression_LeftPart
	:   relational_Expression
	|	numeric_Expression op=(EQUAL | NOTEQUAL) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == EQUAL) {
                operation = I18n.tr("psd.op.equality");
            } else if ($op.getType() == NOTEQUAL) {
                operation = I18n.tr("psd.op.inequality");
            }
            String errorHeader = I18n.tr("psd.equality.sameTypes", operation, $op.text);
	    } (
	        (numericOrString_Expression | numeric_Expression | unknownTypeValue)
	    |   {
	            String msg = I18n.tr("psd.operator.missingRightNumber", $op.text);
                if ($op.getType() == EQUAL && _input.LA(1) == EQUAL) {
                    msg+= I18n.tr("psd.equality.singleSign");
                }
	            notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.number"), $op);
	        }
	    // wrong combinations follow
	    |   relational_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumber_rightBoolean", errorHeader), I18n.tr("psd.expect.number"), $relational_Expression.start, $relational_Expression.stop);}
	    |   string_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumber_rightString", errorHeader), I18n.tr("psd.expect.number"), $string_Expression.start, $string_Expression.stop);}
	    |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumber_rightArray_compareItems", errorHeader, operation), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);}
	    |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.leftNumber_rightNull", errorHeader), I18n.tr("psd.expect.number"), null);}
	    )
	|   string_Expression op=(EQUAL | NOTEQUAL) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == EQUAL) {
                operation = I18n.tr("psd.op.equality");
            } else if ($op.getType() == NOTEQUAL) {
                operation = I18n.tr("psd.op.inequality");
            }
	        String errorHeader = I18n.tr("psd.equality.sameTypes", operation, $op.text);
	    } (
	        (string_Expression | numericOrString_Expression | unknownTypeValue | NULL_LITERAL)
	    |   {
	            String msg = I18n.tr("psd.operator.missingRightString", $op.text);
                if ($op.getType() == EQUAL && _input.LA(1) == EQUAL) {
                    msg+= I18n.tr("psd.equality.singleSign");
                }
	            notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.stringOrNull"), $op);
	        }
	    // wrong combinations follow
	    |   numeric_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString_rightNumber", errorHeader), I18n.tr("psd.expect.string"), $numeric_Expression.start, $numeric_Expression.stop);}
	    |   relational_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString_rightBoolean_compareToString", errorHeader, operation), I18n.tr("psd.expect.string"), $relational_Expression.start, $relational_Expression.stop);}
	    |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString_rightArray_compareItems", errorHeader, operation), I18n.tr("psd.expect.string"), $array_Expression.start, $array_Expression.stop);}
	    )
    |	unknownTypeValue op=(EQUAL | NOTEQUAL) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == EQUAL) {
                operation = I18n.tr("psd.op.equality");
            } else if ($op.getType() == NOTEQUAL) {
                operation = I18n.tr("psd.op.inequality");
            }
	        String errorHeader = I18n.tr("psd.equality.sameTypes", operation, $op.text);
        } (
            (relational_Expression | string_Expression | numericOrString_Expression | numeric_Expression | unknownTypeValue | NULL_LITERAL)
        |   {
                String msg = I18n.tr("psd.operator.missingRight", $op.text);
                if ($op.getType() == EQUAL && _input.LA(1) == EQUAL) {
                    msg+= I18n.tr("psd.equality.singleSign");
                }
                notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.numberStringBooleanNull"), $op);
            }
	    // wrong combinations follow
	    |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.equality.arrayCompare", operation), I18n.tr("psd.expect.numberStringBoolean"), $array_Expression.start, $array_Expression.stop);}
        )
    |	numericOrString_Expression op=(EQUAL | NOTEQUAL) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == EQUAL) {
                operation = I18n.tr("psd.op.equality");
            } else if ($op.getType() == NOTEQUAL) {
                operation = I18n.tr("psd.op.inequality");
            }
	        String errorHeader = I18n.tr("psd.equality.sameTypes", operation, $op.text);
        } (
            (string_Expression | numericOrString_Expression | numeric_Expression | unknownTypeValue | NULL_LITERAL)
        |   {
                String msg = I18n.tr("psd.operator.missingRight", $op.text);
                if ($op.getType() == EQUAL && _input.LA(1) == EQUAL) {
                    msg+= I18n.tr("psd.equality.singleSign");
                }
                notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.numberStringNull"), $op);
            }
	    // wrong combinations follow
	    |   relational_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumberOrString_rightBoolean", errorHeader), I18n.tr("psd.expect.numberSlashString"), $relational_Expression.start, $relational_Expression.stop);}
	    |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNumberOrString_rightArray_compareItems", errorHeader, operation), I18n.tr("psd.expect.numberSlashString"), $array_Expression.start, $array_Expression.stop);}
        )
    |   op=(EQUAL | NOTEQUAL) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == EQUAL) {
                operation = I18n.tr("psd.op.equality");
            } else if ($op.getType() == NOTEQUAL) {
                operation = I18n.tr("psd.op.inequality");
            }
	        String errorHeader = I18n.tr("psd.equality.sameTypes", operation, $op.text);
        } (
            string_Expression {notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftString", $op.text), I18n.tr("psd.expect.stringOrNull"), $op);}
        |   relational_Expression {notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftBoolean", $op.text), I18n.tr("psd.expect.boolean"), $op);}
        |   numeric_Expression {notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $op.text), I18n.tr("psd.expect.number"), $op);}
        |   numericOrString_Expression {notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeft", $op.text), I18n.tr("psd.expect.numberStringNull"), $op);}
        |   unknownTypeValue {notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeft", $op.text), I18n.tr("psd.expect.numberStringBooleanNull"), $op);}
        |   array_Expression {notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeft", $op.text), I18n.tr("psd.expect.null"), $op);}
        |   NULL_LITERAL {notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeft", $op.text), I18n.tr("psd.expect.stringArrayNull"), $op);}
        |   {
                notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeft", $op.text), I18n.tr("psd.expect.numberStringBoolean"), $op);
                String msg = I18n.tr("psd.operator.missingRight", $op.text);
                if ($op.getType() == EQUAL && _input.LA(1) == EQUAL) {
                    msg+= I18n.tr("psd.equality.singleSign");
                }
                notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.numberStringBoolean"), $op);
            }
        )
    // wrong combinations follow
    |	array_Expression op=(EQUAL | NOTEQUAL) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == EQUAL) {
                operation = I18n.tr("psd.op.equality");
            } else if ($op.getType() == NOTEQUAL) {
                operation = I18n.tr("psd.op.inequality");
            }
	        String errorHeader = I18n.tr("psd.equality.sameTypes", operation, $op.text);
        } (
            NULL_LITERAL
        |   numeric_Expression {ruleNotifyErrorListeners(I18n.tr("psd.equality.arrayLeft", $op.text, operation), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);}
        |   relational_Expression {ruleNotifyErrorListeners(I18n.tr("psd.equality.arrayLeft", $op.text, operation), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);}
        |   string_Expression {ruleNotifyErrorListeners(I18n.tr("psd.equality.arrayLeft", $op.text, operation), I18n.tr("psd.expect.string"), $array_Expression.start, $array_Expression.stop);}
        |   array_Expression {notifyErrorListeners($op, I18n.tr("psd.equality.arrayBoth", $op.text, operation), null, null);}
        |   unknownTypeValue {ruleNotifyErrorListeners(I18n.tr("psd.equality.arrayLeft", $op.text, operation), I18n.tr("psd.expect.numberStringBoolean"), $array_Expression.start, $array_Expression.stop);}
        |   numericOrString_Expression {ruleNotifyErrorListeners(I18n.tr("psd.equality.arrayLeft", $op.text, operation), I18n.tr("psd.expect.numberOrString"), $array_Expression.start, $array_Expression.stop);}
        |   {
                String msg = I18n.tr("psd.operator.missingRight", $op.text);
                if ($op.getType() == EQUAL && _input.LA(1) == EQUAL) {
                    msg+= I18n.tr("psd.equality.singleSign");
                }
                notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.null"), $op);
            }
        )
	|   NULL_LITERAL op=(EQUAL | NOTEQUAL) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == EQUAL) {
                operation = I18n.tr("psd.op.equality");
            } else if ($op.getType() == NOTEQUAL) {
                operation = I18n.tr("psd.op.inequality");
            }
	        String errorHeader = I18n.tr("psd.equality.sameTypes", operation, $op.text);
	    } (
	        (string_Expression | array_Expression | numericOrString_Expression | unknownTypeValue | NULL_LITERAL)
	    |   {
	            String msg = I18n.tr("psd.operator.missingRight", $op.text);
                if ($op.getType() == EQUAL && _input.LA(1) == EQUAL) {
                    msg+= I18n.tr("psd.equality.singleSign");
                }
	            notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.stringArrayNull"), $op);
	        }
	    // wrong combinations follow
	    |   numeric_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNull_rightNumber", errorHeader), I18n.tr("psd.expect.stringOrArray"), $numeric_Expression.start, $numeric_Expression.stop);}
	    |   relational_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftNull_rightBoolean", errorHeader), I18n.tr("psd.expect.stringOrArray"), $relational_Expression.start, $relational_Expression.stop);}
	    )
    ;

equality_Expression_RightPart
	:   op=(EQUAL | NOTEQUAL) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == EQUAL) {
                operation = I18n.tr("psd.op.equality");
            } else if ($op.getType() == NOTEQUAL) {
                operation = I18n.tr("psd.op.inequality");
            }
	        String errorHeader = I18n.tr("psd.equality.sameTypes", operation, $op.text);
	    } (
	        (relational_Expression | unknownTypeValue)
        |   {
                String msg = I18n.tr("psd.operator.missingRightBoolean", $op.text);
                if ($op.getType() == EQUAL && _input.LA(1) == EQUAL) {
                    msg+= I18n.tr("psd.equality.singleSign");
                }
                notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.boolean"), $op);
            }
        // wrong combinations follow
        |   numeric_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftBoolean_rightNumber", errorHeader), I18n.tr("psd.expect.boolean"), $numeric_Expression.start, $numeric_Expression.stop);}
        |   string_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftBoolean_rightString", errorHeader), I18n.tr("psd.expect.boolean"), $string_Expression.start, $string_Expression.stop);}
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftBoolean_rightArray_compareItems", errorHeader, operation), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);}
        |   numericOrString_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftBoolean_rightNumberOrString", errorHeader), I18n.tr("psd.expect.boolean"), $numericOrString_Expression.start, $numericOrString_Expression.stop);}
        |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.leftBoolean_rightNull", errorHeader), I18n.tr("psd.expect.boolean"), null);}
        )
    ;

relational_Expression
    :
        relational_Expression_LeftPart (op=(LE | GE | LT | GT) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == LE) {
                operation = I18n.tr("psd.op.lessOrEqual");
            } else if ($op.getType() == GE) {
                operation = I18n.tr("psd.op.greaterOrEqual");
            } else if ($op.getType() == LT) {
                operation = I18n.tr("psd.op.less");
            } else if ($op.getType() == GT) {
                operation = I18n.tr("psd.op.greater");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
        } (
            (numericOrString_Expression | numeric_Expression | unknownTypeValue) {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftBoolean", errorHeader), I18n.tr("psd.expect.number"), $relational_Expression_LeftPart.start, $relational_Expression_LeftPart.stop);}
        |   unary_Boolean_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftBoolean_rightBoolean", errorHeader), "'||', '&&', '=', '!='", null);}
        |   string_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftBoolean_rightString", errorHeader), "'+'", null);}
        |   array_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftBoolean_rightArray", errorHeader), null, null);}
        |   NULL_LITERAL {notifyErrorListeners($op, I18n.tr("psd.sides.leftBoolean_rightNull", errorHeader), null, null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftBoolean", errorHeader), I18n.tr("psd.expect.number"), $relational_Expression_LeftPart.start, $relational_Expression_LeftPart.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            }
        ))*
    ;

relational_Expression_LeftPart
	:   unary_Boolean_Expression
	|   (	numericOrString_Expression
        |	numeric_Expression
        |	unknownTypeValue
        ) op=(LE | GE | LT | GT) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == LE) {
                operation = I18n.tr("psd.op.lessOrEqual");
            } else if ($op.getType() == GE) {
                operation = I18n.tr("psd.op.greaterOrEqual");
            } else if ($op.getType() == LT) {
                operation = I18n.tr("psd.op.less");
            } else if ($op.getType() == GT) {
                operation = I18n.tr("psd.op.greater");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
        } (
                (numericOrString_Expression | numeric_Expression | unknownTypeValue)
            |   {
                    String msg = I18n.tr("psd.operator.missingRightNumber", $op.text);
                    if ($op.getType() == LT && _input.LA(1) == LT || $op.getType() == GT && _input.LA(1) == GT) {
                        msg+= I18n.tr("psd.bitwise.notSupported");
                    }
                    notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.number"), $op);
                }
            // wrong combinations follow
            |   unary_Boolean_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);}
            |   string_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString", errorHeader), I18n.tr("psd.expect.number"), $string_Expression.start, $string_Expression.stop);}
            |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_opItems", errorHeader, operation), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);}
            |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.number"), null);}
            )
    |   op=(LE | GE | LT | GT) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == LE) {
                operation = I18n.tr("psd.op.lessOrEqual");
            } else if ($op.getType() == GE) {
                operation = I18n.tr("psd.op.greaterOrEqual");
            } else if ($op.getType() == LT) {
                operation = I18n.tr("psd.op.less");
            } else if ($op.getType() == GT) {
                operation = I18n.tr("psd.op.greater");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);

            String message = I18n.tr("psd.operator.missingLeftNumber", $op.text);
            if (_input.LT(-2) != null && ($op.getType() == LT || $op.getType() == GT) && _input.LA(-2) == EQUAL && _input.LT(-2).getText().equals("=")) { // valid only for single '=' equal symbol (not valid for '==')
                // check again if there is not any whitespace between the EQUAL and the BANG symbol
                int idx = $op.getStartIndex() - $op.text.length();
                if (idx > -1 && _input.getTokenSource().getInputStream().getText(new Interval(idx, idx)).equals("=")) {
                    message += I18n.tr("psd.operator.didYouMean", $op.text, _input.LT(-2).getText());
                }
            }
            notifyErrorListenersOnPointBefore(message, I18n.tr("psd.expect.number"), $op);
        } (
            (numericOrString_Expression | numeric_Expression | unknownTypeValue)
        |   {
                String msg = I18n.tr("psd.operator.missingRightNumber", $op.text);
                if ($op.getType() == LT && _input.LA(1) == LT || $op.getType() == GT && _input.LA(1) == GT) {
                    msg+= I18n.tr("psd.bitwise.notSupported");
                }
                notifyErrorListenersOnPointAfter(msg, I18n.tr("psd.expect.number"), $op);
            }
        // wrong combinations follow
        |   unary_Boolean_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);}
        |   string_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString", errorHeader), I18n.tr("psd.expect.number"), $string_Expression.start, $string_Expression.stop);}
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_opItems", errorHeader, operation), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);}
        |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.number"), null);}
        )
    |   string_Expression op=(LE | GE | LT | GT) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == LE) {
                operation = I18n.tr("psd.op.lessOrEqual");
            } else if ($op.getType() == GE) {
                operation = I18n.tr("psd.op.greaterOrEqual");
            } else if ($op.getType() == LT) {
                operation = I18n.tr("psd.op.less");
            } else if ($op.getType() == GT) {
                operation = I18n.tr("psd.op.greater");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
        } (
            (numericOrString_Expression | numeric_Expression | unknownTypeValue) {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString_compareOpToString", errorHeader, $op.text), I18n.tr("psd.expect.number"), $string_Expression.start, $string_Expression.stop);}
        |   unary_Boolean_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftString_rightBoolean", errorHeader), "'+'", null);}
        |   string_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftString_rightString", errorHeader), "'=', '!=', '+'", null);}
        |   array_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftString_rightArray", errorHeader), null, null);}
        |   NULL_LITERAL {notifyErrorListeners($op, I18n.tr("psd.sides.leftString_rightNull", errorHeader), "'=', '!=', '+'", null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString", errorHeader), I18n.tr("psd.expect.number"), $string_Expression.start, $string_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            }
        )
    |   array_Expression op=(LE | GE | LT | GT) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == LE) {
                operation = I18n.tr("psd.op.lessOrEqual");
            } else if ($op.getType() == GE) {
                operation = I18n.tr("psd.op.greaterOrEqual");
            } else if ($op.getType() == LT) {
                operation = I18n.tr("psd.op.less");
            } else if ($op.getType() == GT) {
                operation = I18n.tr("psd.op.greater");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
        } (
            (numericOrString_Expression | numeric_Expression | unknownTypeValue) {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftArray_opItems", errorHeader, operation), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);}
        |   unary_Boolean_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftArray_rightBoolean", errorHeader), null, null);}
        |   string_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftArray_rightString", errorHeader), null, null);}
        |   array_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftArray_rightArray_opPairwise", errorHeader, operation), null, null);}
        |   NULL_LITERAL {notifyErrorListeners($op, I18n.tr("psd.sides.leftArray_rightNull", errorHeader), "'=', '!='", null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftArray", errorHeader), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            }
        )
    |   NULL_LITERAL op=(LE | GE | LT | GT) {
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == LE) {
                operation = I18n.tr("psd.op.lessOrEqual");
            } else if ($op.getType() == GE) {
                operation = I18n.tr("psd.op.greaterOrEqual");
            } else if ($op.getType() == LT) {
                operation = I18n.tr("psd.op.less");
            } else if ($op.getType() == GT) {
                operation = I18n.tr("psd.op.greater");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
        } (
            (numericOrString_Expression | numeric_Expression | unknownTypeValue) {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.leftNull", errorHeader), I18n.tr("psd.expect.number"), null);}
        |   unary_Boolean_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftNull_rightBoolean", errorHeader), null, null);}
        |   string_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftNull_rightString", errorHeader), "'+', '=', '!='", null);}
        |   array_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftNull_rightArray", errorHeader), "'=', '!='", null);}
        |   NULL_LITERAL {notifyErrorListeners($op, I18n.tr("psd.sides.leftNull_rightNull", errorHeader), "'=', '!='", null);}
        |   {
                notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.leftNull", errorHeader), I18n.tr("psd.expect.number"), null);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            }
        )
    ;

additive_Expression returns [Double value]
	:
        additive_Expression_LeftPart {$value = $additive_Expression_LeftPart.value;} (
			MINUS multiplicative_Expression {$value = eval($value, $MINUS.type, $multiplicative_Expression.value);}
		|	MINUS (
            	numericOrString_Expression_WithParetheses // parenthesis are needed because of the ordering, which is on the same level: 1 - 2 + pom + 1 <- the part after 1 is NumberOrString otherwise
            |	unknownTypeValue
			|	{notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);}
            ) {$value = null;}
		|   PLUS multiplicative_Expression {$value = eval($value, $PLUS.type, $multiplicative_Expression.value);}
        |   PLUS (numericOrString_Expression_Without_Numeric_Prefix | unknownTypeValue) MINUS {
                String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
            } (
                (multiplicative_Expression | numericOrString_Expression_WithParetheses | unknownTypeValue)
            |   {notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);}
            // wrong combinations follow
            |   unary_Boolean_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);}
            |   atomic_String_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString_numberJoinString", errorHeader), I18n.tr("psd.expect.number"), $atomic_String_Expression.start, $atomic_String_Expression.stop);}
            |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_subtractFromItems", errorHeader), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);}
            |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.number"), null);}
            ) {$value = null;}
        // wrong combinations follow
        |   PLUS string_Expression_Without_Numeric_And_NumericOrString_Prefix MINUS {
                String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
            } (
                multiplicative_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString_subtractToString", errorHeader), "'+'", null);}
            |   unary_Boolean_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString_rightBoolean_stringJoinBoolean", errorHeader), "'+'", null);}
            |   atomic_String_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString_rightString", errorHeader), "'=', '!=', '+'", null);}
            |   array_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString_rightArray", errorHeader), null, null);}
            |   unknownTypeValue {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString", errorHeader), "'=', '!=', '+'", null);}
            |   numericOrString_Expression_WithParetheses {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString", errorHeader), "'=', '!=', '+'", null);}
            |   NULL_LITERAL {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString_rightNull", errorHeader), "'=', '!=', '+'", null);}
            |   {
                    ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString", errorHeader), I18n.tr("psd.expect.number"), $additive_Expression_LeftPart.start, $string_Expression_Without_Numeric_And_NumericOrString_Prefix.stop);
                    notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);
                }
            ) {$value = null;}
        |   MINUS unary_Boolean_Expression {
                $value = null;
                String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
                ruleNotifyErrorListeners(I18n.tr("psd.sides.rightBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);
            }
        |   MINUS atomic_String_Expression {
                $value = null;
                String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
                ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString_numberJoinString", errorHeader), I18n.tr("psd.expect.number"), $atomic_String_Expression.start, $atomic_String_Expression.stop);
            }
        |   MINUS array_Expression {
                $value = null;
                String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
                ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_subtractFromItems", errorHeader), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);
            }
        |   MINUS NULL_LITERAL {
                $value = null;
                String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
                notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.number"), null);
            }
        )*
    ;

additive_Expression_LeftPart returns [Double value]
	:   multiplicative_Expression {$value = $multiplicative_Expression.value;}
	|   (   numericOrString_Expression_Without_Numeric_Prefix // mutual left recursion otherwise + ambiguity in left vs right part (solution could be held by either left or right side with numeric prefix here)
        |	unknownTypeValue) MINUS {
                String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
            } (
                multiplicative_Expression
            |	numericOrString_Expression_WithParetheses
            |	unknownTypeValue
            |   {notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);}
            // wrong combinations follow
            |   unary_Boolean_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);}
            |   atomic_String_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString", errorHeader), I18n.tr("psd.expect.number"), $atomic_String_Expression.start, $atomic_String_Expression.stop);}
            |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_subtractFromItems2", errorHeader), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);}
            |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.number"), null);}
            ) {$value = null;}
    |   MINUS (multiplicative_Expression | numericOrString_Expression_WithParetheses | unknownTypeValue) {$value = null; notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);}
    |   MINUS {$value = null; notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS); notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);}
    // wrong combinations follow
    |   unary_Boolean_Expression MINUS {
            String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
        } (
            multiplicative_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);}
        |   unary_Boolean_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftBoolean_rightBoolean", errorHeader), "'||', '&&', '=', '!='", null);}
        |   atomic_String_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftBoolean_rightString_booleanJoinString", errorHeader), "'+'", null);}
        |   array_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftBoolean_rightArray", errorHeader), null, null);}
        |   unknownTypeValue {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftBoolean", errorHeader), "'||', '&&', '=', '!=', '+'", null);}
        |   numericOrString_Expression_WithParetheses {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftBoolean", errorHeader), I18n.tr("psd.expect.plusOrLeftNumber"), null);}
        |   NULL_LITERAL {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftBoolean_rightNull", errorHeader), null, null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);
            }
        ) {$value = null;}
    |   MINUS unary_Boolean_Expression {
            $value = null;
            String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);
            ruleNotifyErrorListeners(I18n.tr("psd.sides.rightBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);
        }

    |   string_Expression_Without_Numeric_And_NumericOrString_Prefix MINUS {
            String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
        } (
            multiplicative_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString_subtractToString", errorHeader), "'+'", null);}
        |   unary_Boolean_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString_rightBoolean_stringJoinBoolean", errorHeader), "'+'", null);}
        |   atomic_String_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString_rightString", errorHeader), "'=', '!=', '+'", null);}
        |   array_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString_rightArray", errorHeader), null, null);}
        |   unknownTypeValue {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString", errorHeader), "'=', '!=', '+'", null);}
        |   numericOrString_Expression_WithParetheses {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString", errorHeader), "'=', '!=', '+'", null);}
        |   NULL_LITERAL {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftString_rightNull", errorHeader), "'=', '!=', '+'", null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString", errorHeader), I18n.tr("psd.expect.number"), $string_Expression_Without_Numeric_And_NumericOrString_Prefix.start, $string_Expression_Without_Numeric_And_NumericOrString_Prefix.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);
            }
        ) {$value = null;}
    |   MINUS atomic_String_Expression {
            $value = null;
            String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);
            ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString", errorHeader), I18n.tr("psd.expect.number"), $atomic_String_Expression.start, $atomic_String_Expression.stop);
        }

    |   array_Expression MINUS {
            String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
        } (
            multiplicative_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftArray_subtractFromItems", errorHeader), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);}
        |   unary_Boolean_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftArray_rightBoolean", errorHeader), null, null);}
        |   atomic_String_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftArray_rightString", errorHeader), null, null);}
        |   array_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftArray_rightArray_subtractPairwise", errorHeader), null, null);}
        |   unknownTypeValue {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftArray_subtractFromItems", errorHeader), null, null);}
        |   numericOrString_Expression_WithParetheses {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftArray_subtractFromItems", errorHeader), null, null);}
        |   NULL_LITERAL {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftArray_rightNull", errorHeader), "'=', '!='", null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftArray_subtractFromItems2", errorHeader), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);
            }
        ) {$value = null;}
    |   MINUS array_Expression // Will not be used because PLUS can't exist because of the UNARY_PLUS_OR_MINUS_OPERATOR token. Leaving it here anyway....
        {
            $value = null;
            String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);
            ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_subtractFromItems2", errorHeader), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);
        }

    |   NULL_LITERAL MINUS {
            String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
        } (
            multiplicative_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftNull", errorHeader), null, null);}
        |   unary_Boolean_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftNull_rightBoolean", errorHeader), null, null);}
        |   atomic_String_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftNull_rightString", errorHeader), "'=', '!=', '+'", null);}
        |   array_Expression {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftNull_rightArray", errorHeader), "'=', '!='", null);}
        |   unknownTypeValue {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftNull", errorHeader), "'=', '!=' '+'", null);}
        |   numericOrString_Expression_WithParetheses {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftNull", errorHeader), "'=', '!=', '+'", null);}
        |   NULL_LITERAL {notifyErrorListeners($MINUS, I18n.tr("psd.sides.leftNull_rightNull", errorHeader), "'=', '!='", null);}
        |   {
                notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.leftNull", errorHeader), I18n.tr("psd.expect.number"), null);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);
            }
        ) {$value = null;}
    |   MINUS NULL_LITERAL // Will not be used because PLUS can't exist because of the UNARY_PLUS_OR_MINUS_OPERATOR token. Leaving it here anyway....
        {
            $value = null;
            String errorHeader = I18n.tr("psd.minus.numbersOnly", $MINUS.text);
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $MINUS.text), I18n.tr("psd.expect.number"), $MINUS);
            notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.number"), null);
        }
    ;

multiplicative_Expression returns [Double value]
    :
        multiplicative_Expression_LeftPart {$value = $multiplicative_Expression_LeftPart.value;} (multiplicative_Expression_Operator multiplicative_Expression_RightPart[$multiplicative_Expression_Operator.op] {$value = eval($value, $multiplicative_Expression_Operator.op.getType(), $multiplicative_Expression_RightPart.value);})*
    ;

multiplicative_Expression_Operator returns [Token op]
    :
        operator=(MUL | DIV | FLOORDIV | MOD) {$op = $operator;}
    ;

multiplicative_Expression_RightPart [Token op] returns [Double value]
    :
        unary_Numeric_Expression {$value = $unary_Numeric_Expression.value;}
    |   (
            numericOrString_Expression_WithParetheses
        |   unknownTypeValue
        |   {notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $op.getText()), I18n.tr("psd.expect.number"), $op);}
        ) {$value = null;}
    // wrong combinations follow
    |   unary_Boolean_Expression {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.getText(), operation);
            ruleNotifyErrorListeners(I18n.tr("psd.sides.rightBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);
        }
    |   atomic_String_Expression {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.getText(), operation);
            ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString_numberJoinString", errorHeader), I18n.tr("psd.expect.number"), $atomic_String_Expression.start, $atomic_String_Expression.stop);
        }
    |   array_Expression {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.getText(), operation);
            ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_calcItems", errorHeader, operation), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);
        }
    |   NULL_LITERAL {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.getText(), operation);
            notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.number"), null);
        }
    ;

multiplicative_Expression_LeftPart_ValidLeft
    :   
        numericOrString_Expression_WithParetheses 
    |   unknownTypeValue
    ;

multiplicative_Expression_LeftPart_ValidRight
    :   
        unary_Numeric_Expression
    |	numericOrString_Expression_WithParetheses
    |	unknownTypeValue
    ;

multiplicative_Expression_LeftPart returns [Double value]
    :	unary_Numeric_Expression {$value = $unary_Numeric_Expression.value;}
    |   (   multiplicative_Expression_LeftPart_ValidLeft) multiplicative_Expression_Operator {
                $value = null;
                String operation = I18n.tr("psd.op.unknown");
                if ($multiplicative_Expression_Operator.op.getType() == MUL) {
                    operation = I18n.tr("psd.op.multiplication");
                } else if ($multiplicative_Expression_Operator.op.getType() == DIV) {
                    operation = I18n.tr("psd.op.division");
                } else if ($multiplicative_Expression_Operator.op.getType() == FLOORDIV) {
                    operation = I18n.tr("psd.op.integerDivision");
                } else if ($multiplicative_Expression_Operator.op.getType() == MOD) {
                    operation = I18n.tr("psd.op.modulo");
                }
                String errorHeader = I18n.tr("psd.operator.numbersOnly", $multiplicative_Expression_Operator.op.getText(), operation);
            } (
                multiplicative_Expression_LeftPart_ValidRight
            |   {notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $multiplicative_Expression_Operator.op.getText()), I18n.tr("psd.expect.number"), $multiplicative_Expression_Operator.op);}
            // wrong combinations follow
            |   unary_Boolean_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);}
            |   atomic_String_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString", errorHeader), I18n.tr("psd.expect.number"), $atomic_String_Expression.start, $atomic_String_Expression.stop);}
            |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_calcItems", errorHeader, operation), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);}
            |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.number"), null);}
        )
    |   op=(MUL | DIV | FLOORDIV | MOD) (unary_Numeric_Expression | numericOrString_Expression_WithParetheses | unknownTypeValue) {$value = null; notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $op.text), I18n.tr("psd.expect.number"), $op);}
    |   op=(MUL | DIV | FLOORDIV | MOD) {$value = null; notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $op.text), I18n.tr("psd.expect.number"), $op); notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $op.text), I18n.tr("psd.expect.number"), $op);}
    // wrong combinations follow
    |   unary_Boolean_Expression op=(MUL | DIV | FLOORDIV | MOD) {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
        } (
            unary_Numeric_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);}
        |   unary_Boolean_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftBoolean_rightBoolean", errorHeader), "'||', '&&', '=', '!='", null);}
        |   atomic_String_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftBoolean_rightString_booleanJoinString", errorHeader), "'+'", null);}
        |   array_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftBoolean_rightArray", errorHeader), null, null);}
        |   unknownTypeValue {notifyErrorListeners($op, I18n.tr("psd.sides.leftBoolean", errorHeader), "'||', '&&', '=', '!=', '+'", null);}
        |   numericOrString_Expression_WithParetheses {notifyErrorListeners($op, I18n.tr("psd.sides.leftBoolean", errorHeader), I18n.tr("psd.expect.plusOrLeftNumber"), null);}
        |   NULL_LITERAL {notifyErrorListeners($op, I18n.tr("psd.sides.leftBoolean_rightNull", errorHeader), null, null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            }
        )
    |   op=(MUL | DIV | FLOORDIV | MOD) unary_Boolean_Expression {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            ruleNotifyErrorListeners(I18n.tr("psd.sides.rightBoolean", errorHeader), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);
        }

    |   atomic_String_Expression op=(MUL | DIV | FLOORDIV | MOD) {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
        } (
            unary_Numeric_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftString", errorHeader), "'+'", null);}
        |   unary_Boolean_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftString_rightBoolean_stringJoinBoolean", errorHeader), "'+'", null);}
        |   atomic_String_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftString_rightString", errorHeader), "'=', '!=', '+'", null);}
        |   array_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftString_rightArray", errorHeader), null, null);}
        |   unknownTypeValue {notifyErrorListeners($op, I18n.tr("psd.sides.leftString", errorHeader), "'=', '!=', '+'", null);}
        |   numericOrString_Expression_WithParetheses {notifyErrorListeners($op, I18n.tr("psd.sides.leftString", errorHeader), "'=', '!=', '+'", null);}
        |   NULL_LITERAL {notifyErrorListeners($op, I18n.tr("psd.sides.leftString_rightNull", errorHeader), "'=', '!=', '+'", null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftString", errorHeader), I18n.tr("psd.expect.number"), $atomic_String_Expression.start, $atomic_String_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            }
        ) {$value = null;}
    |   op=(MUL | DIV | FLOORDIV | MOD) atomic_String_Expression {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            ruleNotifyErrorListeners(I18n.tr("psd.sides.rightString", errorHeader), I18n.tr("psd.expect.number"), $atomic_String_Expression.start, $atomic_String_Expression.stop);
        }

    |   array_Expression op=(MUL | DIV | FLOORDIV | MOD) {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
        } (
            unary_Numeric_Expression {ruleNotifyErrorListeners(I18n.tr("psd.sides.leftArray_calcItems", errorHeader, operation), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);}
        |   unary_Boolean_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftArray_rightBoolean", errorHeader), null, null);}
        |   atomic_String_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftArray_rightString", errorHeader), null, null);}
        |   array_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftArray_rightArray_calcPairwise", errorHeader, operation), null, null);}
        |   unknownTypeValue {notifyErrorListeners($op, I18n.tr("psd.sides.leftArray_calcItems", errorHeader, operation), null, null);}
        |   numericOrString_Expression_WithParetheses {notifyErrorListeners($op, I18n.tr("psd.sides.leftArray_calcItems", errorHeader, operation), null, null);}
        |   NULL_LITERAL {notifyErrorListeners($op, I18n.tr("psd.sides.leftArray_rightNull", errorHeader), "'=', '!='", null);}
        |   {
                ruleNotifyErrorListeners(I18n.tr("psd.sides.leftArray_calcItems", errorHeader, operation), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            }
        ) {$value = null;}
    |   op=(MUL | DIV | FLOORDIV | MOD) array_Expression // Will not be used because PLUS can't exist because of the UNARY_PLUS_OR_MINUS_OPERATOR token. Leaving it here anyway....
        {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            ruleNotifyErrorListeners(I18n.tr("psd.sides.rightArray_calcItems", errorHeader, operation), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);
        }

    |   NULL_LITERAL op=(MUL | DIV | FLOORDIV | MOD) {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
        } (
            unary_Numeric_Expression {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.leftNull", errorHeader), I18n.tr("psd.expect.number"), null);}
        |   unary_Boolean_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftNull_rightBoolean", errorHeader), null, null);}
        |   atomic_String_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftNull_rightString", errorHeader), "'=', '!=', '+'", null);}
        |   array_Expression {notifyErrorListeners($op, I18n.tr("psd.sides.leftNull_rightArray", errorHeader), "'=', '!='", null);}
        |   unknownTypeValue {notifyErrorListeners($op, I18n.tr("psd.sides.leftNull", errorHeader), "'=', '!=', '+'", null);}
        |   numericOrString_Expression_WithParetheses {notifyErrorListeners($op, I18n.tr("psd.sides.leftNull", errorHeader), "'=', '!=', '+'", null);}
        |   NULL_LITERAL {notifyErrorListeners($op, I18n.tr("psd.sides.leftNull_rightNull", errorHeader), "'=', '!='", null);}
        |   {
                notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.leftNull", errorHeader), I18n.tr("psd.expect.number"), null);
                notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            }
        ) {$value = null;}
    |   op=(MUL | DIV | FLOORDIV | MOD) NULL_LITERAL // Will not be used because PLUS can't exist because of the UNARY_PLUS_OR_MINUS_OPERATOR token. Leaving it here anyway....
        {
            $value = null;
            String operation = I18n.tr("psd.op.unknown");
            if ($op.getType() == MUL) {
                operation = I18n.tr("psd.op.multiplication");
            } else if ($op.getType() == DIV) {
                operation = I18n.tr("psd.op.division");
            } else if ($op.getType() == FLOORDIV) {
                operation = I18n.tr("psd.op.integerDivision");
            } else if ($op.getType() == MOD) {
                operation = I18n.tr("psd.op.modulo");
            }
            String errorHeader = I18n.tr("psd.operator.numbersOnly", $op.text, operation);
            notifyErrorListenersOnPointBefore(I18n.tr("psd.operator.missingLeftNumber", $op.text), I18n.tr("psd.expect.number"), $op);
            notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sides.rightNull", errorHeader), I18n.tr("psd.expect.number"), null);
        }
    ;

unary_Numeric_Expression returns [Double value]
	:	atomic_Numeric_Expression {$value = $atomic_Numeric_Expression.value;}
	|   unaryPlusOrMinusOperator atomic_Numeric_Expression {
            $value = $atomic_Numeric_Expression.value;
            if ($value != null && $unaryPlusOrMinusOperator.text != null && $unaryPlusOrMinusOperator.text.contains("-")) {
                $value = - $value;
            }
        }
    |   unaryPlusOrMinusOperator (numericOrString_Expression_WithParetheses | unknownTypeValue) {$value = null;}
    |   unaryPlusOrMinusOperator {$value = null; notifyErrorListenersOnPointAfter(I18n.tr("psd.sign.missingNumber"), I18n.tr("psd.expect.number"), $unaryPlusOrMinusOperator.stop);}
    // wrong combinations follow
    |   unaryPlusOrMinusOperator unary_Boolean_Expression {
            $value = null;
            ruleNotifyErrorListeners(I18n.tr("psd.sign.boolean"), I18n.tr("psd.expect.number"), $unary_Boolean_Expression.start, $unary_Boolean_Expression.stop);
        }
    |   unaryPlusOrMinusOperator atomic_String_Expression {
            $value = null;
            ruleNotifyErrorListeners(I18n.tr("psd.sign.string"), I18n.tr("psd.expect.number"), $atomic_String_Expression.start, $atomic_String_Expression.stop);
        }
    |   unaryPlusOrMinusOperator array_Expression {
            $value = null;
            ruleNotifyErrorListeners(I18n.tr("psd.sign.array"), I18n.tr("psd.expect.number"), $array_Expression.start, $array_Expression.stop);
        }
    |   unaryPlusOrMinusOperator NULL_LITERAL {
            $value = null;
            notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.sign.null"), I18n.tr("psd.expect.number"), null);
        }
    ;

atomic_Numeric_Expression returns [Double value]
	:	constant_Number {$value = $constant_Number.value;}
    |	LPAR numeric_Expression (
            RPAR {$value = $numeric_Expression.value;}
        |	EOF {
                $value = $numeric_Expression.value;
                notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);
            }
        )
    ;

unary_Boolean_Expression
	:   atomic_Boolean_Expression
    |	BANG {
            String addMsg = "";
            if (_input.LT(-2) != null && _input.LA(-2) == EQUAL && _input.LT(-2).getText().equals("=")) { // valid only for single '=' equal symbol (not valid for '==')
                // check again if there is not any whitespace between the EQUAL and the BANG symbol
                int idx = $BANG.getStartIndex() - $BANG.text.length();
                if (idx > -1 && _input.getTokenSource().getInputStream().getText(new Interval(idx, idx)).equals("=")) {
                    addMsg += I18n.tr("psd.operator.didYouMean", $BANG.text, _input.LT(-2).getText());
                }
            }
        } (
            (atomic_Boolean_Expression | unknownTypeValue)
        |	{notifyErrorListenersOnPointAfter(I18n.tr("psd.operator.missingRightBoolean", $BANG.text), I18n.tr("psd.expect.boolean"), $BANG);}
        // wrong combinations follow
        |   unary_Numeric_Expression {ruleNotifyErrorListeners(I18n.tr("psd.not.number", $BANG.text, addMsg), I18n.tr("psd.expect.boolean"), $unary_Numeric_Expression.start, $unary_Numeric_Expression.stop);}
        |   atomic_String_Expression {ruleNotifyErrorListeners(I18n.tr("psd.not.string", $BANG.text, addMsg), I18n.tr("psd.expect.boolean"), $atomic_String_Expression.start, $atomic_String_Expression.stop);}
        |   array_Expression {ruleNotifyErrorListeners(I18n.tr("psd.not.array", $BANG.text, addMsg), I18n.tr("psd.expect.boolean"), $array_Expression.start, $array_Expression.stop);}
        |   numericOrString_Expression_WithParetheses {ruleNotifyErrorListeners(I18n.tr("psd.not.numberOrString", $BANG.text, addMsg), I18n.tr("psd.expect.boolean"), $numericOrString_Expression_WithParetheses.start, $numericOrString_Expression_WithParetheses.stop);}
        |   NULL_LITERAL {notifyErrorListeners($NULL_LITERAL, I18n.tr("psd.not.null", $BANG.text, addMsg), I18n.tr("psd.expect.boolean"), null);}
        )
    ;

atomic_Boolean_Expression
	:	CONSTANT_BOOLEAN
    |	LPAR boolean_Expression (
            RPAR
        |	EOF {notifyErrorListeners($LPAR, I18n.tr("psd.bracket.missingRoundClose"), "')'", null);}
        )
    ;

//unaryPlusOrMinusOperator
//	:   (PLUS | MINUS)+ //{_input.LA(1) != PLUS && _input.LA(1) != MINUS}?
//	|   (PLUS | MINUS)* (incrementDecrementOperatorSyntaxError (PLUS | MINUS)*)+
//    ;

unaryPlusOrMinusOperator
	:   UNARY_PLUS_OR_MINUS_OPERATOR //{_input.LA(1) != PLUS && _input.LA(1) != MINUS}?
	|   UNARY_PLUS_OR_MINUS_OPERATOR? (incrementDecrementOperatorSyntaxError UNARY_PLUS_OR_MINUS_OPERATOR?)+
    ;

incrementDecrementOperatorSyntaxError
	:
	    doublesign=(INC | DEC) {notifyErrorListeners($doublesign, I18n.tr("psd.sign.double"), null, null);}
    ;
