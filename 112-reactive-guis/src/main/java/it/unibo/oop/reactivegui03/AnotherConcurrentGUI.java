package it.unibo.oop.reactivegui03;

import java.io.Serial;
import java.lang.reflect.InvocationTargetException;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unibo.oop.JFrameUtil;

/**
 * Third experiment with reactive gui.
 */
public final class AnotherConcurrentGUI extends JFrame {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = LoggerFactory.getLogger(AnotherConcurrentGUI.class);
    private final JLabel display = new JLabel();

    /**
     * Builds a new CGUI.
     */
    public AnotherConcurrentGUI() {
        super();
        JFrameUtil.dimensionJFrame(this);
        final JPanel panel = new JPanel();
        panel.add(display);
        final JButton stop = new JButton("stop");
        final JButton down = new JButton("down");
        final JButton up = new JButton("up");
        panel.add(stop);
        panel.add(down);
        panel.add(up);
        this.getContentPane().add(panel);
        this.setVisible(true);
        /*
         * Create the counter agent and start it. This is actually not so good:
         * thread management should be left to
         * java.util.concurrent.ExecutorService
         */
        final Agent agent = new Agent();
        new Thread(agent).start();
        final Agent2 agent2 = new Agent2(agent, stop, up, down);
        new Thread(agent2).start();
        /*
         * Register a listener that stops it
         */
        stop.addActionListener(e -> {agent.stopCounting();
                                    stop.setEnabled(false);
                                    up.setEnabled(false);
                                    down.setEnabled(false);
                                });
        up.addActionListener(e -> agent.increaseCounting());
        down.addActionListener(e -> agent.decreaseCounting());
    }

    /*
     * The counter agent is implemented as a nested class. This makes it
     * invisible outside and encapsulated.
     */
    private final class Agent implements Runnable {
        /*
         * Stop is volatile to ensure visibility. Look at:
         *
         * http://archive.is/9PU5N - Sections 17.3 and 17.4
         *
         * For more details on how to use volatile:
         *
         * http://archive.is/4lsKW
         *
         */
        private volatile boolean stop;
        private volatile boolean inc;
        private int counter;

        @Override
        public void run() {
            while (!this.stop) {
                try {
                    // The EDT doesn't access `counter` anymore, it doesn't need to be volatile
                    final var nextText = Integer.toString(this.counter);
                    SwingUtilities.invokeAndWait(() -> AnotherConcurrentGUI.this.display.setText(nextText));
                    if(this.inc){
                        this.counter++;
                    }
                    else{
                        this.counter--;
                    }
                    
                    Thread.sleep(100);
                } catch (InvocationTargetException | InterruptedException ex) {
                    LOGGER.error(ex.getMessage(), ex);
                }
            }
        }

        /**
         * External command to stop counting.
         */
        public void stopCounting() {
            this.stop = true;
        }

        public void increaseCounting() {
            this.inc = true;
        }

        public void decreaseCounting(){
            this.inc = false;
        }
    }

    private final class Agent2 implements Runnable {
        final Agent agent;
        final JButton stop;
        final JButton down;
        final JButton up;

        public Agent2(final Agent agent, final JButton stop, final JButton down, final JButton up){
            this.agent = agent;
            this.stop = stop;
            this.down = down;
            this.up = up;
        }

        @Override
        public void run(){
            try{
                /**
                 * Aspettiamo 10 secondi
                 */
                Thread.sleep(10_000);

                /**
                 * Fermiamo il contatore
                 */
                agent.stopCounting();
                
                /**
                 * Disattiviamo i pulsanti
                 */
                SwingUtilities.invokeAndWait(() -> {
                    this.stop.setEnabled(false);
                    this.up.setEnabled(false);
                    this.down.setEnabled(false);
                });

            } catch (InvocationTargetException | InterruptedException ex) {
                    LOGGER.error(ex.getMessage(), ex);
            }
        }
    }
}
