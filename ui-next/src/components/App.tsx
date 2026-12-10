import { SafariWarning } from "components/SafariWarning";
import OnboardingQuiz from "components/features/OnboardingQuiz";
import React, { useState } from "react";
import { Outlet } from "react-router";
import { AuthProvider as AuthProviderImport } from "components/features/auth/AuthProvider";
import SideAndTopBarsLayout from "components/layout/SideAndTopBarsLayout";
import { SidebarProvider } from "components/providers/sidebar/context/SidebarContextProvider";
import { UserSettingsProvider } from "shared/UserSettingsProvider";
import { pluginRegistry } from "plugins/registry";
import {
  featureFlags,
  FEATURES,
  isSafari,
  useAPIReleaseVersion,
} from "utils";
import { getThemeAsCSSVariables } from "utils/themeVariables";

// Resolve global components once at module load time (after plugins are registered)
const globalComponents = pluginRegistry.getGlobalComponents();

const AuthProvider = AuthProviderImport as React.ComponentType<{
  children: React.ReactNode;
}>;

const showOnboardingQuiz = featureFlags.isEnabled(
  FEATURES.SHOW_ONBOARDING_QUIZ,
);


// App component that will be used as the root element
export function App() {
  useAPIReleaseVersion({ option: { enabled: true } });

  // Checking responsive width (Mobile)
  const [showSafariWarning, setShowSafariWarning] = useState(isSafari);

  const themeAsCSSVariables = getThemeAsCSSVariables();

  return (
    <AuthProvider>
      <UserSettingsProvider>
        <style>{`
          :root {
            ${themeAsCSSVariables.join("\n")}
          }
        `}</style>

        {showOnboardingQuiz ? <OnboardingQuiz /> : null}

        <SidebarProvider>
          <SideAndTopBarsLayout>
            {showSafariWarning && (
              <SafariWarning {...{ setShowSafariWarning }} />
            )}
            <Outlet />
          </SideAndTopBarsLayout>
        </SidebarProvider>

        {/* Global plugin components (e.g. pollers, invisible side-effect components) */}
        {globalComponents.map((Component, i) => (
          <Component key={i} />
        ))}
      </UserSettingsProvider>
    </AuthProvider>
  );
}
