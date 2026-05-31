import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Vonix City Roleplay WebService",
  description: "Complete backend and user interface for Vonix City",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className="dark">
      <body className="antialiased min-h-screen bg-background text-foreground">
        {children}
      </body>
    </html>
  );
}
