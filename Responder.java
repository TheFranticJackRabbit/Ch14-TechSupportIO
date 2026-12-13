import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.*;
import java.util.*;

/**
 * The responder class represents a response generator object.
 * It is used to generate an automatic response, based on specified input.
 * Input is presented to the responder as a set of words, and based on those
 * words the responder will generate a String that represents the response.
 *
 * Internally, the responder uses a HashMap to associate words with response
 * strings and a list of default responses. If any of the input words is found
 * in the HashMap, the corresponding response is returned. If none of the input
 * words is recognized, one of the default responses is randomly chosen.
 *
 * Chapter 14 changes:
 *   1. fillDefaultResponses reads the new file format, where one response
 *      can be several lines long and a blank line ends the response.
 *   2. (Extra credit) fillResponseMap reads the key words and their
 *      responses from a file instead of having them typed into the code.
 *
 * @author David J. Barnes and Michael Kölling.
 * @author Ashton Harbison (Chapter 14 file reading)
 * @version 2026.12.11
 */
public class Responder
{
    // Used to map key words to responses.
    private HashMap<String, String> responseMap;
    // Default responses to use if we don't recognise a word.
    private ArrayList<String> defaultResponses;
    // The name of the file containing the default responses.
    private static final String FILE_OF_DEFAULT_RESPONSES = "default.txt";
    // The name of the file containing the key words and their responses.
    private static final String FILE_OF_RESPONSES = "responses.txt";
    private Random randomGenerator;

    /**
     * Construct a Responder
     */
    public Responder()
    {
        responseMap = new HashMap<>();
        defaultResponses = new ArrayList<>();
        fillResponseMap();
        fillDefaultResponses();
        randomGenerator = new Random();
    }

    /**
     * Generate a response from a given set of input words.
     *
     * @param words  A set of words entered by the user
     * @return       A string that should be displayed as the response
     */
    public String generateResponse(HashSet<String> words)
    {
        Iterator<String> it = words.iterator();
        while(it.hasNext()) {
            String word = it.next();
            String response = responseMap.get(word);
            if(response != null) {
                return response;
            }
        }
        // If we get here, none of the words from the input line was recognized.
        // In this case we pick one of our default responses (what we say when
        // we cannot think of anything else to say...)
        return pickDefaultResponse();
    }

    /**
     * Enter all the known keywords and their associated responses
     * into our response map. They are read from the file responses.txt.
     *
     * File format: an entry is a group of lines with no blank line inside it.
     *   - The FIRST line of an entry is the key word, or several key words
     *     separated by commas (crash, crashes).
     *   - ALL THE OTHER lines of the entry are the response.
     *   - A blank line ends the entry.
     * Every key word on the first line gets the same response.
     */
    private void fillResponseMap()
    {
        ArrayList<String> entries = readEntries(FILE_OF_RESPONSES);
        for(String entry : entries) {
            // Split the entry into its first line (the keys) and the rest.
            int endOfFirstLine = entry.indexOf('\n');
            if(endOfFirstLine == -1) {
                // Only one line: there are keys but no response. Skip it.
                System.err.println("No response found for: " + entry +
                                   " in " + FILE_OF_RESPONSES);
            }
            else {
                String keyLine = entry.substring(0, endOfFirstLine);
                String response = entry.substring(endOfFirstLine + 1);
                String[] keys = keyLine.split(",");
                for(String key : keys) {
                    key = key.trim().toLowerCase();
                    if(!key.isEmpty()) {
                        responseMap.put(key, response);
                    }
                }
            }
        }
    }

    /**
     * Build up a list of default responses from which we can pick
     * if we don't know what else to say. They are read from a file.
     *
     * File format: lines that follow each other with no blank line between
     * them are ONE response. A blank line marks the end of the response.
     */
    private void fillDefaultResponses()
    {
        defaultResponses.addAll(readEntries(FILE_OF_DEFAULT_RESPONSES));
        // Make sure we have at least one response.
        if(defaultResponses.size() == 0) {
            defaultResponses.add("Could you elaborate on that?");
        }
    }

    /**
     * Read a text file and split it into entries.
     * Lines that follow each other belong to the same entry: each new line
     * is appended to the entry, on a new line. A blank line ends the entry.
     *
     * Two, three or more blank lines in a row are treated the same as one
     * blank line. They never create an empty entry. (The teacher's
     * default.txt has three blank lines in a row, and it still gives
     * exactly 9 responses.)
     *
     * Could a checked exception be used for two or more blank lines in a
     * row? Yes. We could write our own class that extends Exception, throw
     * it here when a second blank line arrives, and add "throws" to this
     * method's header. The compiler would then force the caller to catch
     * it. I chose not to, because extra blank lines are harmless and the
     * program can simply skip them. An exception would stop the reading
     * and lose all the responses that come after the blank lines.
     *
     * @param filename  The name of the file to read.
     * @return          The entries, in the order they are in the file.
     *                  The list is empty if the file could not be read.
     */
    private ArrayList<String> readEntries(String filename)
    {
        ArrayList<String> entries = new ArrayList<>();
        Charset charset = Charset.forName("US-ASCII");
        Path path = Paths.get(filename);
        try (BufferedReader reader = Files.newBufferedReader(path, charset)) {
            // The entry we are building at the moment. Empty means that
            // we are between entries.
            String entry = "";
            String line = reader.readLine();
            while(line != null) {
                if(line.trim().isEmpty()) {
                    // A blank line: the entry (if there is one) is finished.
                    if(!entry.isEmpty()) {
                        entries.add(entry);
                        entry = "";
                    }
                    // If entry is already empty, this is an extra blank
                    // line, and there is nothing to do.
                }
                else if(entry.isEmpty()) {
                    // The first line of a new entry.
                    entry = line.trim();
                }
                else {
                    // Another line of the same entry: append it.
                    entry = entry + "\n" + line.trim();
                }
                line = reader.readLine();
            }
            // The file might not end with a blank line,
            // so save the last entry too.
            if(!entry.isEmpty()) {
                entries.add(entry);
            }
        }
        catch(FileNotFoundException | NoSuchFileException e) {
            System.err.println("Unable to open " + filename);
        }
        catch(IOException e) {
            System.err.println("A problem was encountered reading " +
                               filename);
        }
        return entries;
    }

    /**
     * Randomly select and return one of the default responses.
     * @return     A random default response
     */
    private String pickDefaultResponse()
    {
        // Pick a random number for the index in the default response list.
        // The number will be between 0 (inclusive) and the size of the list (exclusive).
        int index = randomGenerator.nextInt(defaultResponses.size());
        return defaultResponses.get(index);
    }
}
