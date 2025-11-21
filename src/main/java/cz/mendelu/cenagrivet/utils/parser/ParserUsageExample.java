package cz.mendelu.cenagrivet.utils.parser;

/**
 * Example usage of the MeasurementSampleParser.
 * 
 * This class demonstrates various use cases for parsing measurement sample data.
 */
public class ParserUsageExample {

    /**
     * Example 1: Parse a simple CSV file with headers
     */
    public static void parseSimpleCsv() {
        String csvData = 
            "Sample ID,Temperature,Humidity,Timestamp\n" +
            "1,22.5,65,2023-11-16T10:00:00\n" +
            "2,23.1,62,2023-11-16T10:30:00\n" +
            "3,22.8,64,2023-11-16T11:00:00";

        MeasurementSampleParser parser = new MeasurementSampleParser();
        ParsedData result = parser.parse(csvData);

        if (result.isValid()) {
            System.out.println("Parsed successfully!");
            System.out.println("Delimiter detected: " + result.getDelimiter());
            System.out.println("Number of blocks: " + result.getBlockCount());

            for (ParsedDataBlock block : result.getBlocks()) {
                System.out.println("Block: " + block.getIdentifier());
                System.out.println("Columns: " + block.getColumnCount());
                System.out.println("Rows: " + block.getRowCount());

                // Access data
                for (ParsedRow row : block.getRows()) {
                    System.out.println("Row " + row.getRowNumber() + ":");
                    for (ParsedColumn column : block.getColumns()) {
                        String colName = column.getNormalizedHeader();
                        Object value = row.getValue(colName);
                        DataType type = row.getType(colName);
                        System.out.println("  " + colName + " = " + value + " (" + type + ")");
                    }
                }
            }
        } else {
            System.out.println("Parsing failed:");
            for (String error : result.getValidationErrors()) {
                System.out.println("  - " + error);
            }
        }
    }

    /**
     * Example 2: Parse tab-delimited data with metadata
     */
    public static void parseWithMetadata() {
        String data = 
            "Experiment: Temperature Study\n" +
            "Date: 2023-11-16\n" +
            "Operator: John Doe\n" +
            "\n" +
            "Time\tTemperature\tPressure\tActive\n" +
            "10:00\t22.5\t101.3\ttrue\n" +
            "10:30\t23.1\t101.2\tfalse\n" +
            "11:00\t22.8\t101.5\ttrue";

        MeasurementSampleParser parser = new MeasurementSampleParser();
        ParsedData result = parser.parse(data);

        // Access global metadata
        System.out.println("Global Metadata:");
        for (String key : result.getGlobalMetadata().keySet()) {
            System.out.println("  " + key + ": " + result.getGlobalMetadata().get(key));
        }

        // Access data blocks
        for (ParsedDataBlock block : result.getBlocks()) {
            System.out.println("\nData Block: " + block.getBlockType());
            // Process rows...
        }
    }

    /**
     * Example 3: Parse data with multiple blocks
     */
    public static void parseMultipleBlocks() {
        String data = 
            "Main Measurements\n" +
            "ID,Value\n" +
            "1,10.5\n" +
            "2,20.3\n" +
            "\n" +
            "Statistics\n" +
            "Metric,Result\n" +
            "Mean,15.4\n" +
            "StdDev,6.9\n" +
            "\n" +
            "Peak Analysis\n" +
            "Peak_ID,Position,Height\n" +
            "1,100,50.2\n" +
            "2,200,75.8";

        MeasurementSampleParser parser = new MeasurementSampleParser();
        ParsedData result = parser.parse(data);

        System.out.println("Found " + result.getBlockCount() + " blocks:");
        for (ParsedDataBlock block : result.getBlocks()) {
            System.out.println("  - " + block.getBlockType() + ": " + 
                             block.getIdentifier() + " (" + block.getRowCount() + " rows)");
        }
    }

    /**
     * Example 4: Handle missing and invalid values
     */
    public static void handleMissingValues() {
        String data = 
            "ID,Name,Value,Status\n" +
            "1,Sample1,10.5,active\n" +
            "2,,N/A,\n" +
            "3,Sample3,null,inactive\n" +
            "4,Sample4,-,active";

        MeasurementSampleParser parser = new MeasurementSampleParser();
        ParsedData result = parser.parse(data);

        ParsedDataBlock block = result.getBlocks().get(0);
        for (ParsedRow row : block.getRows()) {
            String name = (String) row.getValue("name");
            Object value = row.getValue("value");
            
            if (name == null) {
                System.out.println("Row " + row.getRowNumber() + ": Name is missing");
            }
            if (value == null) {
                System.out.println("Row " + row.getRowNumber() + ": Value is null/invalid");
            }
        }
    }

    /**
     * Example 5: Type conversion with AttributeConverter
     */
    public static void typeConversionExample() {
        // Infer type from header
        DataType type1 = AttributeConverter.inferTypeFromHeader("timestamp");
        System.out.println("'timestamp' inferred as: " + type1); // DATE

        DataType type2 = AttributeConverter.inferTypeFromHeader("count");
        System.out.println("'count' inferred as: " + type2); // INTEGER

        // Infer type from value
        DataType type3 = AttributeConverter.inferTypeFromValue("123.45");
        System.out.println("'123.45' inferred as: " + type3); // FLOAT

        DataType type4 = AttributeConverter.inferTypeFromValue("true");
        System.out.println("'true' inferred as: " + type4); // BOOLEAN

        // Convert values
        Long intValue = (Long) AttributeConverter.convert("42", DataType.INTEGER);
        Double floatValue = (Double) AttributeConverter.convert("3.14", DataType.FLOAT);
        Boolean boolValue = (Boolean) AttributeConverter.convert("yes", DataType.BOOLEAN);

        System.out.println("Converted values: " + intValue + ", " + floatValue + ", " + boolValue);

        // Normalize headers
        String normalized = AttributeConverter.normalizeHeader("Sample Name #1");
        System.out.println("Normalized header: " + normalized); // sample_name_1
    }

    /**
     * Example 6: Access column information
     */
    public static void columnInformation() {
        String data = 
            "Sample Name,Value #1,Test-ID\n" +
            "A,10.5,1";

        MeasurementSampleParser parser = new MeasurementSampleParser();
        ParsedData result = parser.parse(data);

        ParsedDataBlock block = result.getBlocks().get(0);
        for (ParsedColumn column : block.getColumns()) {
            System.out.println("Column " + column.getIndex() + ":");
            System.out.println("  Original: " + column.getOriginalHeader());
            System.out.println("  Normalized: " + column.getNormalizedHeader());
            System.out.println("  Type: " + column.getDataType());
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Example 1: Simple CSV ===");
        parseSimpleCsv();

        System.out.println("\n=== Example 2: With Metadata ===");
        parseWithMetadata();

        System.out.println("\n=== Example 3: Multiple Blocks ===");
        parseMultipleBlocks();

        System.out.println("\n=== Example 4: Missing Values ===");
        handleMissingValues();

        System.out.println("\n=== Example 5: Type Conversion ===");
        typeConversionExample();

        System.out.println("\n=== Example 6: Column Information ===");
        columnInformation();
    }
}