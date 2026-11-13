package com.hcmus.campusnav

import com.hcmus.campusnav.data.CampusDataSource
import com.hcmus.campusnav.navigation.NavigationEngine

class AppContainer(
    val dataSource: CampusDataSource,
    val navigationEngine: NavigationEngine,
)
