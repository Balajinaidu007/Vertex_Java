package ext.vertexvis.download;

        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

        @JsonIgnoreProperties(ignoreUnknown = true)
        public class DataElements {

            private String ticket;
            private String ticketURL;
            private String filename;

            public String getTicket() { return ticket; }
            public void setTicket(String ticket) { this.ticket = ticket; }

            public String getTicketURL() { return ticketURL; }
            public void setTicketURL(String ticketURL) { this.ticketURL = ticketURL; }

            public String getFilename() { return filename; }
            public void setFilename(String filename) { this.filename = filename; }
        }