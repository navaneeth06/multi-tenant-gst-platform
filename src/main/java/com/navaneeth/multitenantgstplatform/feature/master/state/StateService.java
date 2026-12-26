package com.navaneeth.multitenantgstplatform.feature.master.state;

import com.navaneeth.multitenantgstplatform.feature.master.state.dto.StateResponse;

import java.util.List;

public interface StateService {

    List<StateResponse> getStates();
}