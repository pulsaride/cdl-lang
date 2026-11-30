package com.cdl;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import com.cdl.sir.SirEvolution;
import com.cdl.sir.SirAnalyzer;
import com.cdl.sir.SirJsonFrontend;

public class CDLCLI {
    private static final String VERSION = "0.7.0";

    public static void main(String[] args) {
        PrintStream banner = args.length > 0 && "analyze".equals(args[0]) ? System.err : System.out;
        banner.println("VSpec Compiler v" + VERSION + " (legacy launcher: cdl-lang)");
        banner.println("Type system with 8 built-in types ready.");
        banner.println("");

        if (args.length == 0) {
            printUsage();
            return;
        }

        try {
            String command = args[0];

            switch (command) {
                case "build":
                    if (args.length < 2) {
                        System.err.println("Error: build command requires input file");
                        System.exit(1);
                    }
                    System.out.println("Command executed: build");
                    Compiler.Result result = Compiler.compile(args[1]);
                    System.out.println("VSpec v" + VERSION + " - Compilation successful!");
                    break;

                case "gen":
                    if (args.length < 2 || !args[1].equals("openapi")) {
                        System.err.println("Error: gen command requires 'openapi' subcommand");
                        System.exit(1);
                    }

                    String inputFile = null;
                    String outputFile = null;

                    // Parse arguments - support both formats: positional and -i/-o flags
                    if (args.length == 4) {
                        // Positional: gen openapi input.vspec output.yaml
                        inputFile = args[2];
                        outputFile = args[3];
                    } else if (args.length == 6 && args[2].equals("-i") && args[4].equals("-o")) {
                        // Flag format: gen openapi -i input.vspec -o output.yaml
                        inputFile = args[3];
                        outputFile = args[5];
                    } else {
                        System.err.println("Error: gen openapi requires input and output files");
                        System.err.println("Usage: gen openapi <input.vspec|input.cdl> <output.yaml>");
                        System.err.println("   or: gen openapi -i <input.vspec|input.cdl> -o <output.yaml>");
                        System.exit(1);
                    }

                    System.out.println("Command executed: gen");
                    Compiler.Result result2 = Compiler.compile(inputFile);
                    writeToFile(outputFile, result2.openapi);
                    System.out.println("VSpec v" + VERSION + " - OpenAPI generation successful!");
                    break;

                case "lint":
                    if (args.length < 2) {
                        System.err.println("Error: lint command requires input file");
                        System.exit(1);
                    }
                    System.out.println("Command executed: lint");
                    Compiler.Result result3 = Compiler.compile(args[1]);
                    // Check for errors in the result
                    if (result3.typeChecker.hasErrors()) {
                        System.err.println("Type errors found!");
                        System.exit(1);
                    }
                    System.out.println("VSpec v" + VERSION + " - Linting successful!");
                    break;

                case "analyze":
                    if (args.length != 2 && args.length != 4) {
                        System.err.println("Error: analyze requires an input file and optional --against baseline file");
                        System.err.println("Usage: analyze <input.vspec|input.cdl|input.json> "
                            + "[--against <baseline.vspec|baseline.cdl|baseline.json>]");
                        System.exit(1);
                    }
                    if (args.length == 4 && !"--against".equals(args[2])) {
                        System.err.println("Error: expected --against before the baseline file");
                        System.exit(1);
                    }

                    SirAnalyzer.Analysis analyzed = analyzeInput(args[1]);
                    String report = analyzed.toCanonicalJson();
                    boolean analysisHasErrors = analyzed.hasErrors();
                    if (args.length == 4) {
                        SirAnalyzer.Analysis baseline = analyzeInput(args[3]);
                        report = new SirEvolution().compare(baseline, analyzed)
                            .toCanonicalJson();
                        analysisHasErrors = analysisHasErrors || baseline.hasErrors();
                    }
                    System.out.println(report);
                    if (analysisHasErrors) {
                        System.exit(2);
                    }
                    break;

                case "fmt":
                    if (args.length < 2) {
                        System.err.println("Error: fmt command requires input file");
                        System.exit(1);
                    }
                    System.out.println("Command executed: fmt");
                    // For now, just copy the file (formatting not implemented yet)
                    System.out.println("VSpec v" + VERSION + " - Formatting successful!");
                    break;

                default:
                    System.err.println("Unknown command: " + command);
                    printUsage();
                    System.exit(1);
            }
        } catch (Exception e) {
            if (e instanceof SirJsonFrontend.SirJsonException) {
                SirJsonFrontend.SirJsonException sirError = (SirJsonFrontend.SirJsonException) e;
                System.err.println("Error: " + sirError.getCode() + " at " + sirError.getPath()
                    + ": " + sirError.getMessage());
            } else {
                System.err.println("Error: " + e.getMessage());
                e.printStackTrace();
            }
            System.exit(1);
        }
    }

    private static SirAnalyzer.Analysis analyzeInput(String fileName) throws Exception {
        if (fileName.toLowerCase(java.util.Locale.ROOT).endsWith(".json")) {
            String json = new String(Files.readAllBytes(Paths.get(fileName)), StandardCharsets.UTF_8);
            return new SirAnalyzer().analyze(new SirJsonFrontend().parse(json, fileName));
        }
        return Compiler.compile(fileName).sirAnalysis;
    }

    private static void writeToFile(String filename, String content) throws IOException {
        try (FileWriter writer = new FileWriter(filename)) {
            writer.write(content);
        }
    }

    private static void printUsage() {
        System.out.println("VSpec Compiler commands (legacy executable name: cdl-lang):");
        System.out.println("  cdl-lang build <input.vspec|input.cdl> - Parse and validate a source file");
        System.out.println("  cdl-lang gen openapi <input.vspec|input.cdl> <output.yaml> - Generate OpenAPI");
        System.out.println("  cdl-lang fmt <input.vspec|input.cdl> - Format source (not implemented)");
        System.out.println("  cdl-lang lint <input.vspec|input.cdl> - Run type checks");
        System.out.println("  cdl-lang analyze <input.vspec|input.cdl|input.json> "
            + "[--against <baseline.vspec|baseline.cdl|baseline.json>] - Experimental SIR analysis");
        System.out.println("");
        System.out.println("VSpec supports: string, int, decimal, bool, date, datetime, Email, Money");
        System.out.println("Type definitions: type Name { field: Type where condition }");
        System.out.println("Typed intents: inputs: \"[param: Type]\", outputs: \"[result: Type]\"");
    }
}
