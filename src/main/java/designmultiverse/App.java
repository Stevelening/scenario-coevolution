package designmultiverse;

import java.io.File;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

/**
 *
 * @author leningzi
 */
public class App {
    public static void main( String[] args ) throws Exception {
        // A GitBasedDesignMultiverse instance corresponding to a Git repository
        GitBasedDesignMultiverse gitDM = new GitBasedDesignMultiverse("https://github.com/Stevelening/metamodel.git");

        // A FileSystemBasedDesignMultiverse instance corresponding to a file system directory
        // FileSystemBasedDesignMultiverse fsDM = new FileSystemBasedDesignMultiverse("lorem/ipsum/model");

        // Write the content of gitDM into a JSON file
        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);

        File outputFile = new File("output/DesignMultiverse.json");

        // Ensure the output directory exists
        outputFile.getParentFile().mkdirs();
        
        mapper.writeValue(outputFile, gitDM);
    }
}
