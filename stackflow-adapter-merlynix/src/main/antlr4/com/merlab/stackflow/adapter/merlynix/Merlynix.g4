/*
 * Copyright 2026 Merly Abondano
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
/* The grammar of Merlynix, explained in docs/v2/design/MERLYNIX.md (N2.1, DA-029). */
grammar Merlynix;

program     : NL* ((functionDecl | pipelineDecl) (NL+ | EOF))* EOF ;

pipelineDecl: PIPELINE ID NL+ (line NL+)* END ;
line        : INPUT COLON ID (COMMA ID)*                    # input
            | PARAM ID (ASSIGN expression)?                 # param
            | MODEL ID ASSIGN STRING                        # model
            | OUTPUT COLON expression (COMMA expression)*   # output
            | ALERT ID STRING? WHEN expression              # alert
            | statement                                     # step
            ;

functionDecl: FUNCTION ID LPAREN (ID (COMMA ID)*)? RPAREN NL+ (statement NL+)* RETURN expression NL+ END ;

statement   : ID ASSIGN expression                          # assign
            | IF expression NL+ (statement NL+)+ (ELSE NL+ (statement NL+)+)? END   # condition
            | FOR ID ASSIGN expression TO expression (STEP expression)? NL+ (statement NL+)+ END   # count
            | WHILE expression NL+ (statement NL+)+ END         # repeat
            | BREAK                                             # leave
            ;

expression  : expression DOT word arguments                  # action
            | ID arguments                                  # call
            | LPAREN NL* expression NL* RPAREN              # group
            | MINUS expression                              # negative
            | expression (MULT | DIV) NL* expression        # product
            | expression (PLUS | MINUS) NL* expression      # sum
            | expression (GT | LT | GE | LE | EQ | NEQ) NL* expression   # compare
            | NOT expression                                # not
            | expression AND NL* expression                 # and
            | expression OR NL* expression                  # or
            | IF expression THEN expression ELSE expression # choice
            | (NUMBER | STRING | TRUE | FALSE | ID)         # atom
            ;
arguments   : LPAREN NL* (argument (NL* COMMA NL* argument)*)? NL* RPAREN ;
argument    : (word COLON)? expression ;
word        : ID | PIPELINE | FUNCTION | RETURN | END | INPUT | OUTPUT | PARAM | MODEL | ALERT | WHEN | IF | THEN | ELSE
            | AND | OR | NOT | FOR | TO | STEP | WHILE | BREAK | TRUE | FALSE ;   // MerLabCore has such names too

PIPELINE:'pipeline'; FUNCTION:'function'; RETURN:'return'; END:'end'; INPUT:'input'; OUTPUT:'output'; PARAM:'param';
MODEL:'model'; ALERT:'alert'; WHEN:'when'; IF:'if'; THEN:'then'; ELSE:'else'; AND:'and'; OR:'or'; NOT:'not';
FOR:'for'; TO:'to'; STEP:'step'; WHILE:'while'; BREAK:'break';
TRUE:'true'; FALSE:'false';
ID          : [a-zA-Z_] [a-zA-Z_0-9]* ;
NUMBER      : [0-9]+ ('.' [0-9]+)? ([eE] [+-]? [0-9]+)? ;
STRING      : '"' ~["\r\n]* '"' ;
ASSIGN:'='; COLON:':'; COMMA:','; DOT:'.'; LPAREN:'('; RPAREN:')';
PLUS:'+'; MINUS:'-'; MULT:'*'; DIV:'/'; GE:'>='; LE:'<='; EQ:'=='; NEQ:'!='; GT:'>'; LT:'<';
COMMENT     : '//' ~[\r\n]* -> skip ;
BLOCK       : '/*' .*? '*/' -> skip ;
SPACE       : [ \t]+ -> skip ;
NL          : '\r'? '\n' ;
