import java.util.* ;
import java.io.* ;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Dictionary Manager for handling dictionary operations with logging support
 */
public class DictionaryManager {
    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
    private Map<String, List<String>> data = new HashMap<>();
    private String filePath ;
    private ServerGUI logger ;

    public DictionaryManager(String filePath, ServerGUI logger){
        this.filePath = filePath ;
        this.logger = logger ;
        loadFile() ;
    }

    // Helper method to keep the main logic clean
    private void logAction(String action) {
        logger.log("[Thread-" + Thread.currentThread().getId() + "] " + action);
    }

    public List<String> search(String word, String sleepDuration){
        logAction("SEARCH: Attempting to get ReadLock for '" + word + "'");
        rwLock.readLock().lock();
        try{
            logAction("SEARCH: ReadLock acquired.");
            int sleepTime = Integer.parseInt(sleepDuration) ;
            
            logAction("SEARCH: Simulating delay (" + sleepTime + "ms)...");
            Thread.sleep(sleepTime); 
            
            if( data.containsKey(word) ){
                return new ArrayList<>(data.get(word));
            } // if
            else{
                return Arrays.asList("Word not found in dictionary.") ;
            } // else
        }
        catch(InterruptedException ie){
            return Arrays.asList("Thread interrupted: " + ie.getMessage()) ;
        }
        catch(NumberFormatException nfe){
            return Arrays.asList("Error: Invalid sleep duration. " + nfe.getMessage()) ;
        }
        finally{
            rwLock.readLock().unlock();
            logAction("SEARCH: ReadLock released.");
        } // finally
    }

    public String addWord(String word, List<String> meanings, String sleepDuration){
        logAction("ADD: Attempting to get WriteLock for '" + word + "'");
        rwLock.writeLock().lock() ;
        try{
            logAction("ADD: WriteLock acquired.");
            int sleepTime = Integer.parseInt(sleepDuration) ;
            
            logAction("ADD: Simulating delay (" + sleepTime + "ms)...");
            Thread.sleep(sleepTime) ;
            
            if( data.containsKey(word) ){
                return "Error: Word already exists. No action taken." ;
            } // if
            else{
                if (meanings == null || meanings.isEmpty()) {
                    return "Error: Attempting to add a word without an associated meaning.";
                } // if

                data.put(word, meanings) ;
                saveToFile() ;
                return "Word added successfully." ;
            } // else
        }
        catch(NumberFormatException nfe){
            return "Error: Invalid sleep duration. " + nfe.getMessage() ;
        }
        catch(InterruptedException ie){
            return "Error: Thread interrupted. " + ie.getMessage() ;
        }
        finally {
            rwLock.writeLock().unlock() ;
            logAction("ADD: WriteLock released.");
        } // finally
    }

    public String removeWord( String word, String sleepDuration ){
        logAction("REMOVE: Attempting to get WriteLock for '" + word + "'");
        rwLock.writeLock().lock() ;
        try{
            logAction("REMOVE: WriteLock acquired.");
            int sleepTime = Integer.parseInt(sleepDuration) ;
            
            logAction("REMOVE: Simulating delay (" + sleepTime + "ms)...");
            Thread.sleep(sleepTime) ;
            
            if( data.containsKey(word) ){
                data.remove(word) ;
                saveToFile() ;
                return "Word removed successfully." ;
            } // if
            else{
                return "Error: Word not found. No action taken." ;
            } // else
        }
        catch(NumberFormatException nfe){
            return "Error: Invalid sleep duration. " + nfe.getMessage() ;
        }
        catch(InterruptedException ie){
            return "Error: Thread interrupted. " + ie.getMessage() ;
        }
        finally {
            rwLock.writeLock().unlock() ;
            logAction("REMOVE: WriteLock released.");
        } // finally
    }

    public String addAdditionalMeanings(String word, String meaning, String sleepDuration){
        logAction("UPDATE_ADD: Attempting to get WriteLock for '" + word + "'");
        rwLock.writeLock().lock() ;
        try{
            logAction("UPDATE_ADD: WriteLock acquired.");
            int sleepTime = Integer.parseInt(sleepDuration) ;
            
            logAction("UPDATE_ADD: Simulating delay (" + sleepTime + "ms)...");
            Thread.sleep(sleepTime) ;
            
            if( data.containsKey(word) ){
                List<String> temp = data.get(word) ;
                if( !temp.contains(meaning) ){
                    temp.add(meaning) ;
                    saveToFile() ;
                    return "Meanings added successfully." ;
                } // if
                else{
                    return "Error: The meaning already exists for this word. No action taken." ;
                } // else
            } // if
            else{
                return "Error: Word not found. No action taken." ;
            } // else
        }
        catch(NumberFormatException nfe){
            return "Error: Invalid sleep duration. " + nfe.getMessage() ;
        }
        catch(InterruptedException ie){
            return "Error: Thread interrupted. " + ie.getMessage() ;
        }
        finally {
            rwLock.writeLock().unlock() ;
            logAction("UPDATE_ADD: WriteLock released.");
        } // finally
    }

    public String updateMeaning(String word, String existMeanings, String newMeanings, String sleepDuration){
        logAction("UPDATE_EDIT: Attempting to get WriteLock for '" + word + "'");
        rwLock.writeLock().lock() ;
        try{
            logAction("UPDATE_EDIT: WriteLock acquired.");
            int sleepTime = Integer.parseInt(sleepDuration) ;
            
            logAction("UPDATE_EDIT: Simulating delay (" + sleepTime + "ms)...");
            Thread.sleep(sleepTime) ;

            if( data.containsKey(word) ){
                List<String> temp = data.get(word) ;
                int index = temp.indexOf(existMeanings) ;
                if( index == -1 ){
                    return "Error: The specific meaning to update was not found." ;
                } // if

                if( temp.contains(newMeanings) ){
                    return "Error: The new meaning already exists for this word." ;
                } // if

                temp.set(index, newMeanings) ;
                saveToFile() ; 
                return "Success: Meaning updated." ;
            } // if
            else{
                return "Error: Word not found. No action taken." ;
            } // else
        }
        catch(NumberFormatException nfe){
            return "Error: Invalid sleep duration. " + nfe.getMessage() ;
        }
        catch(InterruptedException ie){
            return "Error: Thread interrupted. " + ie.getMessage() ;
        }
        finally {
            rwLock.writeLock().unlock() ;
            logAction("UPDATE_EDIT: WriteLock released.");
        } // finally
    }

    private void loadFile(){
        File file = new File(filePath) ; 
        if( !file.exists() ) {
            logAction("FILE: No existing dictionary file found.");
            return ;
        } // if

        try( BufferedReader br = new BufferedReader(new FileReader(file))){
            String line ; 
            while( ( line = br.readLine() ) != null ){
                String[] parts = line.split(":", 2) ;
                if( parts.length == 2 ){
                    String word = parts[0].trim() ;
                    String[] meaningArray = parts[1].trim().split("\\|") ;
                    List<String> meaningList = new ArrayList<>(Arrays.asList(meaningArray)) ;
                    data.put(word, meaningList) ;
                } // if
            } // while
            logAction("FILE: Loaded " + data.size() + " entries.");
        }
        catch( IOException ioe ){
            logAction("FILE ERROR: Failed to load file: " + ioe.getMessage());
        } // catch
    }

    private void saveToFile(){
        try( PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(filePath)))) {
            for( String word : data.keySet()){
                List<String> meaningList = data.get(word) ;
                String line = String.join( "|", meaningList) ;
                pw.println( word + ":" + line ) ;
            } // for
            logAction("FILE: Dictionary saved successfully.");
        } 
        catch( IOException ioe ){
            logAction("FILE ERROR: Failed to save file: " + ioe.getMessage());
        } // catch
    }
}