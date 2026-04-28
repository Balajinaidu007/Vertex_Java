package ext.vertexvis.download;

        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

        @JsonIgnoreProperties(ignoreUnknown = true)
        public class DownloadTicketResponse {

            private boolean success;
            private int statusCode;
            private TicketData data;

            public boolean isSuccess() { return success; }
            public void setSuccess(boolean success) { this.success = success; }

            public int getStatusCode() { return statusCode; }
            public void setStatusCode(int statusCode) { this.statusCode = statusCode; }

            public TicketData getData() { return data; }
            public void setData(TicketData data) { this.data = data; }
        }