package org.xdawn.as4.compiler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class IrPipelineTest {
    @Test
    void lowersAstAndFoldsNumericConstants() {
        Ast.Program ast = parse("const answer = 1 + 2 * 3; print(answer);");

        Ir.Program unoptimized = new IrGenerator().generate(ast);
        Ir.Declare declaration = assertInstanceOf(Ir.Declare.class,
                unoptimized.instructions().getFirst());
        assertInstanceOf(Ir.Binary.class, declaration.initializer());

        Ir.Program optimized = new IrOptimizer().optimize(unoptimized);
        Ir.Declare optimizedDeclaration = assertInstanceOf(Ir.Declare.class,
                optimized.instructions().getFirst());
        Ir.Constant value = assertInstanceOf(Ir.Constant.class, optimizedDeclaration.initializer());
        assertEquals(0, ((BigDecimal) value.value()).compareTo(new BigDecimal("7")));
    }

    @Test
    void preservesDivisionByZeroForTheRuntimeDiagnostic() {
        Ir.Program optimized = new IrOptimizer().optimize(
                new IrGenerator().generate(parse("print(1 / 0);")));

        Ir.Print print = assertInstanceOf(Ir.Print.class, optimized.instructions().getFirst());
        Ir.Binary expression = assertInstanceOf(Ir.Binary.class, print.expression());
        assertEquals(TokenType.SLASH, expression.operator());
        assertEquals(new SourceLocation(1, 9), expression.location());
    }

    private Ast.Program parse(String source) {
        return new Parser(new Lexer(source).scanTokens()).parse();
    }
}
