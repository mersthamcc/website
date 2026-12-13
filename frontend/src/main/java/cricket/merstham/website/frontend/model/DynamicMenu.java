package cricket.merstham.website.frontend.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import cricket.merstham.shared.dto.ContactCategory;
import cricket.merstham.shared.dto.Message;
import cricket.merstham.shared.dto.StaticPage;
import cricket.merstham.shared.dto.Venue;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@JsonSerialize
@JsonIgnoreProperties(ignoreUnknown = true)
public class DynamicMenu implements Serializable {
    @Serial private static final long serialVersionUID = -6368286500803693831L;

    @JsonProperty private List<Venue> venues = new ArrayList<>();
    @JsonProperty private List<Integer> seasons = new ArrayList<>();
    ;
    @JsonProperty private List<ContactCategory> contactCategories = new ArrayList<>();
    ;
    @JsonProperty private Map<String, List<StaticPage>> menus = new HashMap<>();
    @JsonProperty private Message banner;
}
