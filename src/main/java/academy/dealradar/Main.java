package academy.dealradar;

import academy.dealradar.cli.DealRadarCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

public final class Main {

    private static final Logger LOG = LoggerFactory.getLogger(Main.class);

    private Main() {}

    public static void main(String[] args) {
        LOG.debug("Аргументы запуска: {}", String.join(" ", args));

        int exitCode = new CommandLine(new DealRadarCommand()).execute(args);
        System.exit(exitCode);
    }
}
