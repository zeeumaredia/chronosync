package io.chronosync.infrastructure.persistence.rocksdb;

import java.util.Objects;
import org.rocksdb.Options;

/**
 * Plain-Java configuration holder for a RocksDB instance.
 *
 * <p>Instances are created via the static factory {@link #defaultConfig(String)} or
 * the fluent {@link Builder}. No Spring annotations are used; wiring is handled
 * by the spring-boot-starter module.
 *
 * <p>Example usage:
 * <pre>{@code
 * RocksDBConfig config = RocksDBConfig.defaultConfig("/var/lib/chronosync/events");
 * Options opts = config.buildOptions();
 * RocksDB db = RocksDB.open(opts, config.getDataDirectory());
 * }</pre>
 *
 * @author ChronoSync Team
 * @since 0.1.0
 */
public final class RocksDBConfig {

  /** Default maximum number of open files RocksDB may keep. */
  private static final int DEFAULT_MAX_OPEN_FILES = 500;

  /** Default write-buffer size in megabytes. */
  private static final long DEFAULT_WRITE_BUFFER_SIZE_MB = 64L;

  /** Megabytes to bytes conversion factor. */
  private static final long BYTES_PER_MB = 1024L * 1024L;

  /** Directory where RocksDB stores its SST files and WAL. */
  private final String dataDirectory;

  /** Maximum number of files RocksDB keeps open simultaneously. */
  private final int maxOpenFiles;

  /** Size of the RocksDB write buffer in megabytes. */
  private final long writeBufferSizeMb;

  /**
   * When {@code true}, RocksDB will create the database directory if it does not exist.
   *
   * <p>Defaults to {@code true} in {@link #defaultConfig(String)}.
   */
  private final boolean createIfMissing;

  private RocksDBConfig(Builder builder) {
    this.dataDirectory    = Objects.requireNonNull(builder.dataDirectory,
                               "Data directory must not be null");
    this.maxOpenFiles     = builder.maxOpenFiles;
    this.writeBufferSizeMb = builder.writeBufferSizeMb;
    this.createIfMissing  = builder.createIfMissing;
  }

  // -------------------------------------------------------------------------
  // Static factories
  // -------------------------------------------------------------------------

  /**
   * Creates a {@code RocksDBConfig} with sensible production defaults.
   *
   * <ul>
   *   <li>Max open files: {@value #DEFAULT_MAX_OPEN_FILES}</li>
   *   <li>Write buffer: {@value #DEFAULT_WRITE_BUFFER_SIZE_MB} MB</li>
   *   <li>Create if missing: {@code true}</li>
   * </ul>
   *
   * @param dataDirectory path to the directory where RocksDB stores its data
   * @return configured {@code RocksDBConfig} instance
   * @throws NullPointerException if {@code dataDirectory} is {@code null}
   */
  public static RocksDBConfig defaultConfig(String dataDirectory) {
    return new Builder(dataDirectory)
        .maxOpenFiles(DEFAULT_MAX_OPEN_FILES)
        .writeBufferSizeMb(DEFAULT_WRITE_BUFFER_SIZE_MB)
        .createIfMissing(true)
        .build();
  }

  /**
   * Returns a new {@link Builder} seeded with the given data directory.
   *
   * @param dataDirectory path to the RocksDB data directory
   * @return new builder instance
   */
  public static Builder builder(String dataDirectory) {
    return new Builder(dataDirectory);
  }

  // -------------------------------------------------------------------------
  // RocksDB Options factory
  // -------------------------------------------------------------------------

  /**
   * Builds a configured {@link Options} instance from this configuration.
   *
   * <p>Callers are responsible for closing the returned {@link Options} when it is
   * no longer needed (RocksDB options are native resources):
   * <pre>{@code
   * try (Options opts = config.buildOptions()) {
   *     db = RocksDB.open(opts, config.getDataDirectory());
   * }
   * }</pre>
   *
   * @return fully configured {@link Options}
   */
  public Options buildOptions() {
    Options options = new Options();
    options.setCreateIfMissing(createIfMissing);
    options.setMaxOpenFiles(maxOpenFiles);
    options.setWriteBufferSize(writeBufferSizeMb * BYTES_PER_MB);
    return options;
  }

  // -------------------------------------------------------------------------
  // Accessors
  // -------------------------------------------------------------------------

  /**
   * Returns the file-system path to the RocksDB data directory.
   *
   * @return data directory path
   */
  public String getDataDirectory() {
    return dataDirectory;
  }

  /**
   * Returns the maximum number of open files RocksDB is allowed to keep.
   *
   * @return max open files
   */
  public int getMaxOpenFiles() {
    return maxOpenFiles;
  }

  /**
   * Returns the write-buffer size in megabytes.
   *
   * @return write buffer size in MB
   */
  public long getWriteBufferSizeMb() {
    return writeBufferSizeMb;
  }

  /**
   * Returns whether RocksDB should create the database directory if it does not exist.
   *
   * @return {@code true} if RocksDB should auto-create the directory
   */
  public boolean isCreateIfMissing() {
    return createIfMissing;
  }

  @Override
  public String toString() {
    return String.format(
        "RocksDBConfig{dataDir='%s', maxOpenFiles=%d, writeBufferMb=%d, createIfMissing=%b}",
        dataDirectory, maxOpenFiles, writeBufferSizeMb, createIfMissing);
  }

  // -------------------------------------------------------------------------
  // Builder
  // -------------------------------------------------------------------------

  /**
   * Fluent builder for {@link RocksDBConfig}.
   */
  public static final class Builder {

    private final String dataDirectory;
    private int maxOpenFiles     = DEFAULT_MAX_OPEN_FILES;
    private long writeBufferSizeMb = DEFAULT_WRITE_BUFFER_SIZE_MB;
    private boolean createIfMissing = true;

    private Builder(String dataDirectory) {
      this.dataDirectory = Objects.requireNonNull(dataDirectory,
          "Data directory must not be null");
    }

    /**
     * Sets the maximum number of files RocksDB keeps open simultaneously.
     *
     * @param maxOpenFiles positive integer; {@code -1} means unlimited
     * @return this builder
     */
    public Builder maxOpenFiles(int maxOpenFiles) {
      this.maxOpenFiles = maxOpenFiles;
      return this;
    }

    /**
     * Sets the RocksDB write-buffer size in megabytes.
     *
     * @param writeBufferSizeMb positive number of megabytes
     * @return this builder
     * @throws IllegalArgumentException if the value is not positive
     */
    public Builder writeBufferSizeMb(long writeBufferSizeMb) {
      if (writeBufferSizeMb <= 0) {
        throw new IllegalArgumentException("writeBufferSizeMb must be positive");
      }
      this.writeBufferSizeMb = writeBufferSizeMb;
      return this;
    }

    /**
     * Configures whether RocksDB creates the data directory if absent.
     *
     * @param createIfMissing {@code true} to auto-create
     * @return this builder
     */
    public Builder createIfMissing(boolean createIfMissing) {
      this.createIfMissing = createIfMissing;
      return this;
    }

    /**
     * Builds and returns the configured {@link RocksDBConfig}.
     *
     * @return new {@code RocksDBConfig}
     */
    public RocksDBConfig build() {
      return new RocksDBConfig(this);
    }
  }
}
