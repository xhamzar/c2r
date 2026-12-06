pub mod application;
pub mod domain;
pub mod infrastructure;
pub mod presentation;

use dioxus::prelude::*;
use presentation::routes::C2rRoute;

pub fn launch_app() {
    dioxus::launch(App);
}

#[component]
pub fn App() -> Element {
    application::use_init_app_state();
    rsx! {
        document::Stylesheet { href: asset!("/assets/c2r.css") }
        Router::<C2rRoute> {}
    }
}
