package services.dotcomrendering

import common.GuLogging
import conf.switches.Switches.{DCRFronts, DCRNetworkFronts}
import implicits.Requests._
import model.PressedPage
import play.api.mvc.RequestHeader

object FrontChecks {

  /** This is the list that DCR will accept, otherwise the validation fails, resulting in an error.
    *
    * **It must be kept in sync manually.**
    *
    * @see
    *   https://github.com/guardian/dotcom-rendering/blob/07b8f29decc1/dotcom-rendering/src/types/front.ts#L61-L83
    */
  val SUPPORTED_COLLECTIONS: Set[String] =
    Set(
      "fixed/thrasher",
      "nav/list",
      "nav/media-list",
      "news/most-popular",
      "scrollable/highlights",
      "flexible/general",
      "scrollable/small",
      "scrollable/medium",
      "scrollable/feature",
      "static/feature/2",
      "static/medium/4",
    )

  def hasOnlySupportedCollections(faciaPage: PressedPage) =
    faciaPage.collections.forall(collection => SUPPORTED_COLLECTIONS.contains(collection.collectionType))
}

object FaciaPicker extends GuLogging {

  def dcrChecks(faciaPage: PressedPage)(implicit request: RequestHeader): Map[String, Boolean] = {
    Map(
      ("hasOnlySupportedCollections", FrontChecks.hasOnlySupportedCollections(faciaPage)),
    )
  }

  def getTier(faciaPage: PressedPage)(implicit request: RequestHeader): RenderType = {
    lazy val checks = dcrChecks(faciaPage)
    lazy val dcrSwitchEnabled = DCRFronts.isSwitchedOn
    lazy val dcrCouldRender = checks.values.forall(checkValue => checkValue)
    lazy val isNetworkFront = faciaPage.isNetworkFront
    lazy val dcrNetworkFrontsSwitchEnabled = DCRNetworkFronts.isSwitchedOn

    val tier =
      decideTier(
        request.isRss,
        request.forceDCROff,
        request.forceDCR,
        dcrSwitchEnabled,
        dcrCouldRender,
        isNetworkFront,
        dcrNetworkFrontsSwitchEnabled,
      )

    logTier(faciaPage, dcrCouldRender, checks, tier)

    tier
  }

  def decideTier(
      isRss: Boolean,
      forceDCROff: Boolean,
      forceDCR: Boolean,
      dcrSwitchEnabled: Boolean,
      dcrCouldRender: Boolean,
      isNetworkFront: Boolean,
      dcrNetworkFrontsSwitchEnabled: Boolean,
  ): RenderType = {
    if (isRss) LocalRender
    else if (forceDCROff) LocalRender
    else if (forceDCR) RemoteRender
    else if (dcrCouldRender && dcrSwitchEnabled) {
      isNetworkFront match {
        case false                                 => RemoteRender
        case true if dcrNetworkFrontsSwitchEnabled => RemoteRender
        case _                                     => LocalRender
      }
    } else LocalRender
  }

  private def logTier(
      faciaPage: PressedPage,
      dcrCouldRender: Boolean,
      checks: Map[String, Boolean],
      tier: RenderType,
  )(implicit request: RequestHeader): Unit = {
    val tierReadable = if (tier == RemoteRender) "dotcomcomponents" else "web"
    val checksToString = checks.map { case (key, value) =>
      (key, value.toString)
    }
    val properties =
      Map(
        "dcrFrontsSwitchOn" -> DCRFronts.isSwitchedOn.toString,
        "dcrNetworksFrontsSwitchOn" -> DCRNetworkFronts.isSwitchedOn.toString,
        "dcrCouldRender" -> dcrCouldRender.toString,
        "isFront" -> "true",
        "tier" -> tierReadable,
      ) ++ checksToString

    DotcomFrontsLogger.logger.logRequest(s"front executing in $tierReadable", properties, faciaPage)
  }
}
