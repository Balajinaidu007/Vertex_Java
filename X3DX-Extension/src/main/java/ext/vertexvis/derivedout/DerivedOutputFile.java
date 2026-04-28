package ext.vertexvis.derivedout;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class DerivedOutputFile {

    private String id;
    private boolean visible;
    private boolean downloadable;
    private boolean isExternal;
    private String format;
    private String filename;
    private long filesize;
    private String title;
    private String checksum;
    private String synchroStamp;
    private String converterName;
    private boolean isSync;
    private StreamAttributes streamAttributes;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    public boolean isDownloadable() { return downloadable; }
    public void setDownloadable(boolean downloadable) { this.downloadable = downloadable; }

    public boolean isExternal() { return isExternal; }
    public void setExternal(boolean external) { isExternal = external; }

    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }

    public String getFilename() { return filename; }
    public void setFilename(String filename) { this.filename = filename; }

    public long getFilesize() { return filesize; }
    public void setFilesize(long filesize) { this.filesize = filesize; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getChecksum() { return checksum; }
    public void setChecksum(String checksum) { this.checksum = checksum; }

    public String getSynchroStamp() { return synchroStamp; }
    public void setSynchroStamp(String synchroStamp) { this.synchroStamp = synchroStamp; }

    public String getConverterName() { return converterName; }
    public void setConverterName(String converterName) { this.converterName = converterName; }

    public boolean isSync() { return isSync; }
    public void setSync(boolean sync) { isSync = sync; }

    public StreamAttributes getStreamAttributes() { return streamAttributes; }
    public void setStreamAttributes(StreamAttributes streamAttributes) { this.streamAttributes = streamAttributes; }
	@Override
	public String toString() {
		return "DerivedOutputFile [id=" + id + ", visible=" + visible + ", downloadable=" + downloadable
				+ ", isExternal=" + isExternal + ", format=" + format + ", filename=" + filename + ", filesize="
				+ filesize + ", title=" + title + ", checksum=" + checksum + ", synchroStamp=" + synchroStamp
				+ ", converterName=" + converterName + ", isSync=" + isSync + ", streamAttributes=" + streamAttributes
				+ "]";
	}
    
}