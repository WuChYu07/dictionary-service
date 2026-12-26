import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.net.* ;
import java.io.* ;

/**
 * Dictionary Client GUI
 * The window layout started from a skeleton provided in the course.
 * Each button sends one line to the server and waits for one line back.
 */
public class DictionaryClientGUI extends JFrame {

    // GUI Components
    private JTextField wordField;
    private JTextArea meaningArea;
    private JTextField existingMeaningField;
    private JTextField newMeaningField;
    private JTextArea resultArea;
    private JButton searchButton;
    private JButton addWordButton;
    private JButton removeWordButton;
    private JButton addMeaningButton;
    private JButton updateMeaningButton;
    private JLabel statusLabel;

    // Connection status
    private boolean isConnected = false;

    private Socket socket ;
    private BufferedReader in ;
    private PrintWriter out ;
    private int sleepDuration ;
    
    public DictionaryClientGUI() {
        initializeGUI();
    }

    private void initializeGUI() {
        setTitle("Dictionary Client");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Create main panels
        add(createConnectionPanel(), BorderLayout.NORTH);
        add(createOperationsPanel(), BorderLayout.CENTER);
        add(createResultPanel(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
        setResizable(true);
    }

    private JPanel createConnectionPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(new TitledBorder("Connection Status"));

        statusLabel = new JLabel("Not Connected");
        statusLabel.setForeground(Color.RED);
        panel.add(statusLabel);

        return panel;
    }

    private JPanel createOperationsPanel() {
        JPanel mainPanel = new JPanel(new GridLayout(2, 2, 10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Search Word Panel
        mainPanel.add(createSearchPanel());

        // Add Word Panel
        mainPanel.add(createAddWordPanel());

        // Remove Word Panel
        mainPanel.add(createRemoveWordPanel());

        // Update Operations Panel
        mainPanel.add(createUpdatePanel());

        return mainPanel;
    }

    private JPanel createSearchPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new TitledBorder("Search Word"));

        wordField = new JTextField();
        searchButton = new JButton("Search");

        panel.add(new JLabel("Word:"), BorderLayout.WEST);
        panel.add(wordField, BorderLayout.CENTER);
        panel.add(searchButton, BorderLayout.EAST);

        searchButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                searchWord();
            }
        });

        return panel;
    }

    private JPanel createAddWordPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new TitledBorder("Add New Word"));

        JPanel inputPanel = new JPanel(new GridLayout(3, 2, 5, 5));

        JTextField addWordField = new JTextField();
        meaningArea = new JTextArea(3, 20);
        meaningArea.setLineWrap(true);
        meaningArea.setWrapStyleWord(true);
        JScrollPane meaningScroll = new JScrollPane(meaningArea);

        addWordButton = new JButton("Add Word");

        inputPanel.add(new JLabel("Word:"));
        inputPanel.add(addWordField);
        inputPanel.add(new JLabel("Meaning(s):"));
        inputPanel.add(meaningScroll);
        inputPanel.add(new JLabel(""));
        inputPanel.add(addWordButton);

        panel.add(inputPanel, BorderLayout.CENTER);

        addWordButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addWord(addWordField.getText(), meaningArea.getText());
            }
        });

        return panel;
    }

    private JPanel createRemoveWordPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new TitledBorder("Remove Word"));

        JTextField removeWordField = new JTextField();
        removeWordButton = new JButton("Remove");

        panel.add(new JLabel("Word:"), BorderLayout.WEST);
        panel.add(removeWordField, BorderLayout.CENTER);
        panel.add(removeWordButton, BorderLayout.EAST);

        removeWordButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                removeWord(removeWordField.getText());
            }
        });

        return panel;
    }

    private JPanel createUpdatePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new TitledBorder("Update Operations"));

        JPanel operationsPanel = new JPanel(new GridLayout(3, 2, 5, 5));

        JTextField updateWordField = new JTextField();
        existingMeaningField = new JTextField();
        newMeaningField = new JTextField();

        addMeaningButton = new JButton("Add Meaning");
        updateMeaningButton = new JButton("Update Meaning");

        operationsPanel.add(new JLabel("Word:"));
        operationsPanel.add(updateWordField);
        operationsPanel.add(new JLabel("Existing Meaning:"));
        operationsPanel.add(existingMeaningField);
        operationsPanel.add(new JLabel("New Meaning:"));
        operationsPanel.add(newMeaningField);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.add(addMeaningButton);
        buttonPanel.add(updateMeaningButton);

        panel.add(operationsPanel, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        addMeaningButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if( !existingMeaningField.getText().isEmpty() ) {
                    displayResult("Error: Existing meaning field should be empty when adding a new meaning.");
                    return;
                } // if
                
                addMeaning(updateWordField.getText(), newMeaningField.getText());
            }
        });

        updateMeaningButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateMeaning(updateWordField.getText(),
                        existingMeaningField.getText(),
                        newMeaningField.getText());
            }
        });

        return panel;
    }

    private JPanel createResultPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new TitledBorder("Results"));

        resultArea = new JTextArea(8, 50);
        resultArea.setEditable(false);
        resultArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(resultArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // Communication with the server

    public void connectToServer(String serverAddress, int serverPort) {
        try{
            socket = new Socket(serverAddress, serverPort) ;
            in = new BufferedReader(new InputStreamReader(socket.getInputStream())) ;
            out = new PrintWriter(socket.getOutputStream(), true) ;
            setConnectionStatus(true) ;
            displayResult("Successfully connected to " + serverAddress + ":" + serverPort + ", sleep duration: " + sleepDuration + "ms") ;
        }
        catch( IOException ioe ){
            setConnectionStatus(false) ;
            displayResult("Error: Unable to connect to server. " + ioe.getMessage()) ;
        }
        
    }

    public void disconnect(){
        try {
        
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null && !socket.isClosed()) {
                socket.close();
            } // if
            setConnectionStatus(false);
            displayResult("Disconnected from server.");
        } catch (IOException e) {
            displayResult("Error while disconnecting: " + e.getMessage());
        }
    }

    /**
     * Send one command line and return the reply.
     * Returns null, after disconnecting, if the server closed the connection.
     */
    private String sendRequest(String command) throws IOException {
        out.println(command) ;
        String response = in.readLine() ;
        if( response == null ){
            displayResult("Error: Server closed the connection.") ;
            disconnect() ;
        } // if
        return response ;
    }

    /**
     * ':' and '|' separate the fields of the protocol, so they cannot be typed in a field
     */
    private boolean hasSeparator(String text) {
        if( text.contains(":") || text.contains("|") ){
            displayResult("Error: ':' and '|' cannot be used in words or meanings.") ;
            return true ;
        } // if
        return false ;
    }

    /**
     * Search for a word in the dictionary
     */
    private void searchWord() {
        String word = wordField.getText().trim();
        if (word.isEmpty()) {
            displayResult("Error: Please enter a word to search.");
            return;
        }
        if( hasSeparator(word) ) return ;

        displayResult("Searching for: " + word);
        
        try {
            String response = sendRequest("SEARCH:" + word + ":" + sleepDuration) ;
            if( response == null ) return ;

            if( !response.equals("Word not found in dictionary.") && !response.startsWith("Error:") ){
                String[] meanings = response.split("\\|") ;
                StringBuilder sb = new StringBuilder() ;
                sb.append( "\nMeanings for " + word + ":\n" ) ;
                for( String meaning : meanings ){
                    sb.append("- " + meaning + "\n") ;
                }
                displayResult(sb.toString());
            } // if
            else {
                // Word not found or rejected
                displayResult("Server response: " + response);
            } // else
            
        } 
        catch (IOException ioe) {
            displayResult("Error: I/O error while communicating with server. " + ioe.getMessage()) ;
            disconnect() ;
        }
        

    }

    /**
     * Add a new word with meanings to the dictionary
     */
    private void addWord(String word, String meanings) {
        if (word.trim().isEmpty() || meanings.trim().isEmpty()) {
            displayResult("Error: Both word and meaning(s) are required.");
            return;
        }
        // One meaning per line, or several on one line separated by |
        meanings = meanings.trim().replaceAll("\\s*\\R\\s*", "|") ;
        if( hasSeparator(word) || hasSeparator(meanings.replace("|", "")) ) return ;

        displayResult("Adding word: " + word);
        try{
            String response = sendRequest("ADD:" + word + ":" + meanings + ":" + sleepDuration) ;
            if( response != null ) displayResult("Server response: " + response) ;
        } 
        catch (IOException ioe) {
            displayResult("Error: I/O error while communicating with server. " + ioe.getMessage()) ;
            disconnect() ;
        }
    }

    /**
     * Remove a word from the dictionary
     */
    private void removeWord(String word) {
        if (word.trim().isEmpty()) {
            displayResult("Error: Please enter a word to remove.");
            return;
        }
        if( hasSeparator(word) ) return ;

        displayResult("Removing word: " + word);
        try{
            String response = sendRequest("REMOVE:" + word + ":" + sleepDuration) ;
            if( response != null ) displayResult("Server response: " + response) ;
        } 
        catch (IOException ioe) {
            displayResult("Error: I/O error while communicating with server. " + ioe.getMessage()) ;
            disconnect() ;
        }
    }

    /**
     * Add a new meaning to an existing word
     */
    private void addMeaning(String word, String newMeaning) {
        if (word.trim().isEmpty() || newMeaning.trim().isEmpty()) {
            displayResult("Error: Both word and new meaning are required.");
            return;
        }
        if( hasSeparator(word) || hasSeparator(newMeaning) ) return ;

        displayResult("Adding a meaning to: " + word);
        try{
            String response = sendRequest("ADDMEANING:" + word + ":" + newMeaning + ":" + sleepDuration) ;
            if( response != null ) displayResult("Server response: " + response) ;
        } 
        catch (IOException ioe) {
            displayResult("Error: I/O error while communicating with server. " + ioe.getMessage()) ;
            disconnect() ;
        }
    }

    /**
     * Update an existing meaning of a word
     */
    private void updateMeaning(String word, String existingMeaning, String newMeaning) {
        if (word.trim().isEmpty() || existingMeaning.trim().isEmpty() || newMeaning.trim().isEmpty()) {
            displayResult("Error: Word, existing meaning, and new meaning are all required.");
            return;
        }
        if( hasSeparator(word) || hasSeparator(existingMeaning) || hasSeparator(newMeaning) ) return ;

        displayResult("Updating a meaning of: " + word);
        try{
            String response = sendRequest("UPDATE:" + word + ":" + existingMeaning + ":" + newMeaning + ":" + sleepDuration) ;
            if( response != null ) displayResult("Server response: " + response) ;
        } 
        catch (IOException ioe) {
            displayResult("Error: I/O error while communicating with server. " + ioe.getMessage()) ;
            disconnect() ;
        }
    }

    /**
     * Display result in the result area
     */
    private void displayResult(String result) {
        resultArea.append(java.time.LocalTime.now() + ": " + result + "\n");
        resultArea.setCaretPosition(resultArea.getDocument().getLength());
    }

    /**
     * Update connection status
     */
    public void setConnectionStatus(boolean connected) {
        this.isConnected = connected;
        if (connected) {
            statusLabel.setText("Connected");
            statusLabel.setForeground(Color.GREEN);
        } else {
            statusLabel.setText("Not Connected");
            statusLabel.setForeground(Color.RED);
        }

        // Enable/disable buttons based on connection status
        searchButton.setEnabled(connected);
        addWordButton.setEnabled(connected);
        removeWordButton.setEnabled(connected);
        addMeaningButton.setEnabled(connected);
        updateMeaningButton.setEnabled(connected);
    }

    public static void main(String[] args) {
        if (args.length < 3) {
            System.out.println("Usage: java -cp out DictionaryClientGUI <addr> <port> <sleep-duration>");
            return;
        } // if

        String address = args[0] ;
        String tmpPort = args[1] ;
        String tmpSleepDuration = args[2] ;
        
        int intport = 0 ;
        int intsleepDuration = 0 ;
        try{
            intport = Integer.parseInt(tmpPort) ;
            intsleepDuration = Integer.parseInt(tmpSleepDuration) ;
        }
        catch( NumberFormatException nfe ){
            System.out.println("Error: Port and sleep duration must be integers.");
            return;
        }

        
        int port = intport ;
        int sleepDuration = intsleepDuration ;
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception e) {
                    // Will use default look and feel
                }

                DictionaryClientGUI gui = new DictionaryClientGUI();
                gui.setVisible(true);

                gui.sleepDuration = sleepDuration ;
                gui.connectToServer(address, port) ;
            }
        });
    }
}