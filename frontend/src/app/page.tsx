import { CategoryGrid } from "@/components/marketplace/category-grid";
import { Footer } from "@/components/marketplace/footer";
import { Hero } from "@/components/marketplace/hero";
import { AgentSection, DeliveryTrustSection, FinalCta, HowItWorks, SellerSection } from "@/components/marketplace/landing-sections";
import { LiveCatalogSection } from "@/components/marketplace/live-catalog-section";
import { Navbar } from "@/components/marketplace/navbar";

export default function Home() {
  return (
    <div className="min-h-screen bg-background">
      <Navbar />
      <main>
        <Hero />
        <CategoryGrid />
        <LiveCatalogSection />
        <HowItWorks />
        <AgentSection />
        <SellerSection />
        <DeliveryTrustSection />
        <FinalCta />
      </main>
      <Footer />
    </div>
  );
}
