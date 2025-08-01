import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.*;

public class Main {

    static class Point {
        final int xCoord;
        final BigInteger yCoord;

        Point(int xCoord, BigInteger yCoord) {
            this.xCoord = xCoord;
            this.yCoord = yCoord;
        }
    }

    public static void main(String[] args) throws IOException {
        Path inputFile = Paths.get("input.json");

        if (!Files.exists(inputFile) || !Files.isReadable(inputFile)) {
            System.err.println("Cannot read input.json at " + inputFile.toAbsolutePath());
            System.exit(1);
        }

        String jsonContent = Files.readString(inputFile);

        String keysBlock = extractObject(jsonContent, "keys");
        int totalPoints = extractInt(keysBlock, "n");
        int requiredPoints = extractInt(keysBlock, "k");

        List<Point> points = new ArrayList<>();
        for (int i = 1; i <= totalPoints && points.size() < requiredPoints; i++) {
            String key = String.valueOf(i);
            if (!jsonContent.contains("\"" + key + "\""))
                continue;

            String pointData = extractObject(jsonContent, key);
            int base = Integer.parseInt(extractString(pointData, "base"));
            String encodedValue = extractString(pointData, "value");
            BigInteger decodedY = decodeBase(encodedValue, base);

            points.add(new Point(i, decodedY));
        }

        if (points.size() < requiredPoints) {
            System.err.println("Found only " + points.size() + " points, but required: " + requiredPoints);
            System.exit(2);
        }

        BigInteger constantTerm = interpolateAtZero(points);
        System.out.println(constantTerm);
    }

    // --- JSON Utilities ---

    private static String extractObject(String json, String key) {
        int index = json.indexOf("\"" + key + "\"");
        if (index < 0)
            throw new IllegalArgumentException("Missing key: " + key);
        int start = json.indexOf("{", index);
        int depth = 0;
        for (int i = start; i < json.length(); i++) {
            char ch = json.charAt(i);
            if (ch == '{')
                depth++;
            else if (ch == '}') {
                depth--;
                if (depth == 0)
                    return json.substring(start, i + 1);
            }
        }
        throw new IllegalArgumentException("Unmatched braces for key: " + key);
    }

    private static int extractInt(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+)");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find())
            return Integer.parseInt(matcher.group(1));
        throw new IllegalArgumentException("Could not extract int for key: " + key);
    }

    private static String extractString(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find())
            return matcher.group(1);
        throw new IllegalArgumentException("Could not extract string for key: " + key);
    }

    // --- Base Conversion ---

    private static BigInteger decodeBase(String value, int base) {
        if (base < Character.MIN_RADIX || base > Character.MAX_RADIX)
            throw new IllegalArgumentException("Invalid base: " + base);

        BigInteger result = BigInteger.ZERO;
        BigInteger multiplier = BigInteger.ONE;
        BigInteger baseBig = BigInteger.valueOf(base);

        for (int i = value.length() - 1; i >= 0; i--) {
            char ch = value.charAt(i);
            int digit = Character.isDigit(ch) ? ch - '0' : Character.toUpperCase(ch) - 'A' + 10;
            if (digit >= base)
                throw new IllegalArgumentException("Invalid digit '" + ch + "' for base " + base);

            result = result.add(multiplier.multiply(BigInteger.valueOf(digit)));
            multiplier = multiplier.multiply(baseBig);
        }

        return result;
    }

    // --- Lagrange Interpolation at x = 0 ---

    private static BigInteger interpolateAtZero(List<Point> points) {
        BigInteger sum = BigInteger.ZERO;
        int count = points.size();

        for (int i = 0; i < count; i++) {
            BigInteger numerator = BigInteger.ONE;
            BigInteger denominator = BigInteger.ONE;
            int xi = points.get(i).xCoord;

            for (int j = 0; j < count; j++) {
                if (i == j)
                    continue;

                int xj = points.get(j).xCoord;
                numerator = numerator.multiply(BigInteger.valueOf(-xj));
                denominator = denominator.multiply(BigInteger.valueOf(xi - xj));
            }

            BigInteger term = points.get(i).yCoord.multiply(numerator).divide(denominator);
            sum = sum.add(term);
        }

        return sum;
    }
}
