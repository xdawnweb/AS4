package org.xdawn.as4.compiler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class As4ToHaxeSourceTest {
    @Test
    void transpilesSupportedDeclarationsExpressionsAndPrintStatements() {
        Ast.Program program = new Parser(new Lexer("""
                const answer = 40 + 2;
                let greeting = "hello";
                print(answer);
                print(greeting);
                """).scanTokens()).parse();

        assertEquals("""
                class AS4Program {
                  static function main():Void {
                    final as4_answer = (40 + 2);
                    var as4_greeting = "hello";
                    trace(as4_answer);
                    trace(as4_greeting);
                  }
                }
                """, new As4ToHaxeSource().generate(program));
    }
}
