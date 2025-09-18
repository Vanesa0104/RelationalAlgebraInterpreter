import java.util.*;
import java.util.regex.*;

public class Main {

    static class Relation {
        String name;
        List<String> attributes;
        List<Map<String, String>> rows;

        Relation(String name, List<String> attributes, List<Map<String, String>> rows) {
            this.name = name;
            this.attributes = attributes;
            this.rows = rows;
        }

        public String toString() {
            if (rows.isEmpty()) return "(No matching rows)\n";

            StringBuilder sb = new StringBuilder();
            sb.append(String.join("\t", attributes)).append("\n");
            for (Map<String, String> row : rows) {
                for (int i = 0; i < attributes.size(); i++) {
                    sb.append(row.get(attributes.get(i)));
                    if (i < attributes.size() - 1) sb.append("\t");
                }
                sb.append("\n");
            }
            return sb.toString();
        }
    }

    // Selection (σ)
    /*
    Filters rows based on a condition provided by the user

    Condition provided in the string in the Attribute Operator Value format
    (Age > 30, DeptID = d1, etc.)

    Parameters: rel -> the relation to apply the select on
                condtionStr -> the user's condition for the select

    Returns: new relation that only contains the 'selected' rows
    */
    static Relation select(Relation rel, String conditionStr) {
        // splits the cond using regex to extract attri. and value
        String[] parts = conditionStr.split("\\s*(<=|>=|!=|=|<|>)\\s*");
        if (parts.length != 2) {
            throw new RuntimeException("Invalid condition: " + conditionStr);
        }

        // column to compare on
        String attr = parts[0].trim();
        // removes quotes from val.
        String value = parts[1].trim().replaceAll("\"", "");
        // extract operator from og cond. string
        String op = conditionStr.replaceAll(parts[0], "").replaceAll(parts[1], "").trim();

        //Loops through rows and evalutes for cond.
        List<Map<String, String>> newRows = new ArrayList<>();
        for (Map<String, String> row : rel.rows) {
            String val = row.get(attr);
            // Continue, not found
            if (val == null) continue;
            // Found a row, keeps it
            if (compare(val, op, value)) {
                newRows.add(row);
            }
        }
        return new Relation(rel.name + "_sel", rel.attributes, newRows);
    }

    // Projection (π)
    /*
    Creates a new relation by keeping only specified columns from the og
    relation and getting rid of the rest

    Parameters:
    rel: inpute relation to project from
    columns: list of column names to grab

    Returns:
    new relation of desired/projected columns

    ALSO:
    Throws RunExecp if specfic column not found
    Keeps order provided
    */ 
    static Relation project(Relation rel, List<String> columns) {
        List<Map<String, String>> newRows = new ArrayList<>();
       
        for (Map<String, String> row : rel.rows) {
            // For new rows
            Map<String, String> newRow = new LinkedHashMap<>();

            // Loops through
            for (String col : columns) {
                // removes whitespace
                col = col.trim();
                if (!rel.attributes.contains(col)) {
                    throw new RuntimeException("Attribute not found: " + col);
                }
                // keeps row of desired column
                newRow.put(col, row.get(col));
            }
            // Adds to new relation
            newRows.add(newRow);
        }
        // returns desired results
        return new Relation(rel.name + "_proj", columns, newRows);
    }

    // Natural Join (⋈)
    /*
    Joins rows where values in common attributes match

    Parameters:
    r1, r2 -> input relations

    Returns:
    new relation with combined attributes and matching rows
    */
    static Relation join(Relation r1, Relation r2) {
        List<String> common = new ArrayList<>();
        // Find common attributes
        for (String attr : r1.attributes) {
            if (r2.attributes.contains(attr)) {
                common.add(attr);
            }
        }

        // Create the schema (union of attributes)
        List<String> newAttrs = new ArrayList<>(r1.attributes);
        for (String attr : r2.attributes) {
            if (!newAttrs.contains(attr)) {
                newAttrs.add(attr);
            }
        }

        List<Map<String, String>> newRows = new ArrayList<>();

        // Combine rows with matching values in common attributes
        for (Map<String, String> row1 : r1.rows) {
            for (Map<String, String> row2 : r2.rows) {
                boolean match = true;
                for (String attr : common) {
                    if (!row1.get(attr).equals(row2.get(attr))) {
                        match = false;
                        break;
                    }
                }
                if (match) {
                    Map<String, String> newRow = new LinkedHashMap<>(row1);
                    for (String attr : r2.attributes) {
                        if (!newRow.containsKey(attr)) {
                            newRow.put(attr, row2.get(attr));
                        }
                    }
                    newRows.add(newRow);
                }
            }
        }

        return new Relation("join_result", newAttrs, newRows);
    }

    // Union (U)
    /*
    Combines two relations with the same schema into one, 
    but with no duplicates rows

    Parameters:
    r1, r2 -> input relations (MUST: identical attribute names and order)

    Returns:
    new relation containing all unique rows from both relations
*/
    static Relation union(Relation r1, Relation r2) {
        if (!r1.attributes.equals(r2.attributes)) {
            throw new RuntimeException("Relations must have the same schema for union");
        }
        List<Map<String, String>> newRows = new ArrayList<>(r1.rows);
        for (Map<String, String> row2 : r2.rows) {
            if (!newRows.contains(row2)) {
                newRows.add(row2);
            }
        }
        return new Relation(r1.name + "_union_" + r2.name, r1.attributes, newRows);
    }

    // Intersection (∩)
    /*
    Finds all rows that are common to both input relations

    Parameters:
    r1, r2 -> input relations (must have same schema)

    Returns:
    new relation containing rows found in both r1 and r2
    */
    static Relation intersection(Relation r1, Relation r2) {
        if (!r1.attributes.equals(r2.attributes)) {
            throw new RuntimeException("Relations must have the same schema for intersection");
        }
        List<Map<String, String>> newRows = new ArrayList<>();
        for (Map<String, String> row1 : r1.rows) {
            if (r2.rows.contains(row1)) {
                newRows.add(row1);
            }
        }
        return new Relation(r1.name + "_intersect_" + r2.name, r1.attributes, newRows);
    }

    // Minus (-)
    /*
    Computes the difference between two relations (R1 - R2)
    Keeps all rows from R1 that are NOT present in R2.

    Parameters:
    r1, r2 -> input relations (must have same schema)

    Returns:
    new relation containing only rows in r1 that are not in r2.
    */
    static Relation minus(Relation r1, Relation r2) {
        if (!r1.attributes.equals(r2.attributes)) {
            throw new RuntimeException("Relations must have the same schema for minus");
        }
        List<Map<String, String>> newRows = new ArrayList<>();
        for (Map<String, String> row1 : r1.rows) {
            if (!r2.rows.contains(row1)) {
                newRows.add(row1);
            }
        }
        return new Relation(r1.name + "_minus_" + r2.name, r1.attributes, newRows);
    }

    // Helper method to compare rows for equality
    /*
    Compares two rows (Map<String, String>) based on provided attributes list.

    Returns true if all corresponding attribute values match.
    */
    static boolean rowEquals(Map<String, String> r1, Map<String, String> r2, List<String> attrs) {
        for (String attr : attrs) {
            if (!Objects.equals(r1.get(attr), r2.get(attr))) {
                return false;
            }
        }
        return true;
    }

    // Helper for comparisons
    static boolean compare(String a, String op, String b) {
        try {
            int x = Integer.parseInt(a);
            int y = Integer.parseInt(b);
            return switch (op) {
                case "=" -> x == y;
                case "!=" -> x != y;
                case "<" -> x < y;
                case ">" -> x > y;
                case "<=" -> x <= y;
                case ">=" -> x >= y;
                default -> false;
            };
        } catch (NumberFormatException e) {
            return switch (op) {
                case "=" -> a.equals(b);
                case "!=" -> !a.equals(b);
                default -> false;
            };
        }
    }

    // Parse relation from user text
    /*
    Parses a user-defined textual relation into a Relation object

    RuntimeException if the header or rows are invalid
    */
    static Relation parseRelation(String input) {
        // Pattern to match header like: R1 (A, B) = {
        Pattern headerPattern = Pattern.compile("(\\w+)\\s*\\(([^)]+)\\)\\s*=\\s*\\{");
        Matcher matcher = headerPattern.matcher(input);

        // If header is not correct format, throw error
        if (!matcher.find()) throw new RuntimeException("Invalid relation header");

        // takes rel name
        String name = matcher.group(1);

        // Extract attr. list
        String[] attrArray = matcher.group(2).split(",");
        List<String> attributes = new ArrayList<>();
        for (String attr : attrArray) {
            // cleans/trims
            attributes.add(attr.trim());
        }

        // extracts data inside
        String[] rowsText = input.split("\\{", 2)[1].split("}", 2)[0].trim().split("\n");
        List<Map<String, String>> rows = new ArrayList<>();
        for (String rowLine : rowsText) {
            // skips empty lines/no data
            if (rowLine.trim().isEmpty()) continue;

            // split via commas
            String[] values = rowLine.trim().split(",");
            if (values.length != attributes.size()) {
                throw new RuntimeException("Row does not match attributes: " + rowLine);
            }

            // creates map from attr. -> value
            Map<String, String> row = new LinkedHashMap<>();
            for (int i = 0; i < attributes.size(); i++) {
                row.put(attributes.get(i), values[i].trim());
            }

            //adds parsed row to list
            rows.add(row);
        }

        return new Relation(name, attributes, rows);
    }

    // Finds the position of the matching closing parenthesis 
    // for a given opening parenthesis

    // This function is used in parsing nested relational algebra expressions
    static int findMatchingParen(String str, int openPos) {
        int count = 0;
        for (int i = openPos; i < str.length(); i++) {
            if (str.charAt(i) == '(') count++;
            else if (str.charAt(i) == ')') count--;
            if (count == 0) return i;
        }
        return -1; // no matching found
    }

    // Recursive query parser
    /*
    This function parses and evaluates relational algebra queries recursively

    Supports the operation

    Returns Relation object resulting from desired query
    */
    static Relation parseQuery(String query, Map<String, Relation> relations) {
        query = query.trim();

        if (query.startsWith("project")) {
            int open = query.indexOf('(');
            int close = findMatchingParen(query, open);
            if (close == -1) throw new RuntimeException("Mismatched parentheses in query");

            // Extract attributes after "project" and before '('
            String colsPart = query.substring("project".length(), open).trim();
            List<String> cols = Arrays.asList(colsPart.split(","));
            
            String inner = query.substring(open + 1, close);
            Relation sub = parseQuery(inner, relations);
            return project(sub, cols);

        } else if (query.startsWith("select")) {
            int open = query.indexOf('(');
            int close = findMatchingParen(query, open);
            if (close == -1) throw new RuntimeException("Mismatched parentheses in query");

            String cond = query.substring("select".length(), open).trim();
            String inner = query.substring(open + 1, close);
            Relation sub = parseQuery(inner, relations);
            return select(sub, cond);

        } else if (query.startsWith("join")) {
            // Expecting format: join Relation1 Relation2
            String[] parts = query.split("\\s+");
            if (parts.length != 3) throw new RuntimeException("Invalid join query format, expected: join Relation1 Relation2");
            Relation r1 = relations.get(parts[1]);
            Relation r2 = relations.get(parts[2]);
            if (r1 == null || r2 == null) throw new RuntimeException("Relation not found in join");
            return join(r1, r2);

        } else if (query.startsWith("union")) {
            // splits into "union", "A", "B"
            String[] parts = query.split("\\s+", 3); 
            if (parts.length != 3) throw new RuntimeException("Invalid union query format");
            Relation r1 = parseQuery(parts[1], relations);
            Relation r2 = parseQuery(parts[2], relations);
            return union(r1, r2);
        
        } else if (query.startsWith("intersection")) {
            // splits into "intersection", "A", "B"
            String[] parts = query.split("\\s+", 3);
            if (parts.length != 3) throw new RuntimeException("Invalid intersection query format");
            Relation r1 = parseQuery(parts[1], relations);
            Relation r2 = parseQuery(parts[2], relations);
            return intersection(r1, r2);

        } else if (query.startsWith("minus")) {
            // splits into "minus", "A", "B"
            String[] parts = query.split("\\s+", 3);
            if (parts.length != 3) throw new RuntimeException("Invalid minus query format");
            Relation r1 = parseQuery(parts[1], relations);
            Relation r2 = parseQuery(parts[2], relations);
            return minus(r1, r2);

        } else if (relations.containsKey(query)) {
            return relations.get(query);

        } else {
            throw new RuntimeException("Relation not found or invalid query part: " + query);
        }
    }

    // Main
    // Loops until user decides to quit
    // Takes user input
   public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        Map<String, Relation> relations = new HashMap<>();

        boolean running = true;

        while (running) {
            // If no relations defined, force user to define at least once
            if (relations.isEmpty()) {
                System.out.println("Enter relation definitions: \n(type END on an empty line to finish):\n\n");
                while (true) {
                    StringBuilder relationText = new StringBuilder();
                    String line = "";

                    // Read one relation block until '}' line found
                    while (scanner.hasNextLine()) {
                        line = scanner.nextLine().trim();
                        if (line.equalsIgnoreCase("END")) {
                            break; // end input for all relations
                        }
                        relationText.append(line).append("\n");
                        if (line.equals("}")) {
                            // End of one relation block, parse and store it
                            try {
                                Relation relation = parseRelation(relationText.toString());
                                relations.put(relation.name, relation);
                                System.out.println("Relation '" + relation.name + "' loaded.");
                            } catch (Exception e) {
                                System.err.println("Error parsing relation: " + e.getMessage());
                            }
                            break;
                        }
                    }

                    if (line.equalsIgnoreCase("END")) {
                        break;
                    }
                }
            }

            System.out.println("\nEnter relational algebra query: \n(e.g., project Name ( select Age > 30 ( Employees ) )):\n\n");
            String query = scanner.nextLine();

            try {
                Relation result = parseQuery(query, relations);
                System.out.println("\nResult:\n");
                System.out.println(result);
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
            }

            System.out.println("What would you like to do next?");
            System.out.println("1. Define new relation definitions");
            System.out.println("2. Enter another query");
            System.out.println("3. Exit");
            System.out.print("Enter your choice (1/2/3): ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    // Clear existing relations or keep and add more
                    System.out.println("Enter relation definitions (type END on an empty line to finish):");
                    while (true) {
                        StringBuilder relationText = new StringBuilder();
                        String line = "";

                        while (scanner.hasNextLine()) {
                            line = scanner.nextLine().trim();
                            if (line.equalsIgnoreCase("END")) {
                                break;
                            }
                            relationText.append(line).append("\n");
                            if (line.equals("}")) {
                                try {
                                    Relation relation = parseRelation(relationText.toString());
                                    relations.put(relation.name, relation);
                                    System.out.println("\nRelation '" + relation.name + "' loaded.\n");
                                } catch (Exception e) {
                                    System.err.println("Error parsing relation: " + e.getMessage());
                                }
                                break;
                            }
                        }

                        if (line.equalsIgnoreCase("END")) {
                            break;
                        }
                    }
                    break;

                case "2":
                    // Continues the loop and asks for next query
                    break;

                case "3":
                    System.out.println("Exiting program.");
                    running = false;
                    break;

                default:
                    System.out.println("Invalid choice. Continuing...");
                    break;
            }
        }

        scanner.close();
    }

}
