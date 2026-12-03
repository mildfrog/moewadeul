package archfixture.modulith.weather.forecast.application;

import archfixture.modulith.member.account.application.MemberLookup;

public class ForecastService {

    public String subscriber(MemberLookup lookup, long id) {
        return lookup.nickname(id);
    }
}
