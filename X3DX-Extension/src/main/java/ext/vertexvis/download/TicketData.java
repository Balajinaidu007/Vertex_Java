package ext.vertexvis.download;

        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

        @JsonIgnoreProperties(ignoreUnknown = true)
        public class TicketData {

            private String doid;
            private DataElements dataelements;

            public String getDoid() { return doid; }
            public void setDoid(String doid) { this.doid = doid; }

            public DataElements getDataelements() { return dataelements; }
            public void setDataelements(DataElements dataelements) { this.dataelements = dataelements; }
        }